package com.healthcare.appointments.appointment;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.appointments.appointment.dto.AppointmentDto;
import com.healthcare.appointments.appointment.dto.BookRequest;
import com.healthcare.appointments.appointment.dto.HistoryDto;
import com.healthcare.appointments.common.ApiException;
import com.healthcare.appointments.doctor.Doctor;
import com.healthcare.appointments.doctor.DoctorRepository;
import com.healthcare.appointments.outbox.OutboxEntry;
import com.healthcare.appointments.outbox.OutboxRepository;
import com.healthcare.appointments.payment.PaymentService;
import com.healthcare.appointments.slot.AvailabilitySlot;
import com.healthcare.appointments.slot.AvailabilitySlotRepository;
import com.healthcare.appointments.user.User;
import com.healthcare.appointments.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointments;
    private final AppointmentHistoryRepository history;
    private final AvailabilitySlotRepository slots;
    private final DoctorRepository doctors;
    private final UserRepository users;
    private final OutboxRepository outbox;
    private final ObjectMapper json;
    private final PaymentService paymentService;

    @Transactional
    public AppointmentDto book(Long userId, BookRequest req) {
        AvailabilitySlot slot = slots.findAndLock(req.slotId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "slot_not_found"));

        if (slot.getCapacity() <= 0) {
            throw new ApiException(HttpStatus.CONFLICT, "slot_full");
        }
        slot.setCapacity(slot.getCapacity() - 1);
        slots.save(slot);

        Appointment appt = Appointment.builder()
                .userId(userId)
                .doctorId(slot.getDoctorId())
                .slotId(slot.getId())
                .slotStart(slot.getSlotStart())
                .status(Appointment.Status.PENDING_NOTIFICATION)
                .notes(req.notes())
                .build();
        try {
            appointments.save(appt);
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(HttpStatus.CONFLICT, "already_booked");
        }

        history.save(AppointmentHistory.builder()
                .appointmentId(appt.getId())
                .toStatus(appt.getStatus().name())
                .note("Appointment created")
                .build());

        publishOutbox(appt);

        return toDto(appt);
    }

    @Transactional
    public AppointmentDto cancel(Long userId, Long appointmentId) {
        Appointment appt = appointments.findById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "appointment_not_found"));
        if (!appt.getUserId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "not_your_appointment");
        }
        if (appt.getStatus() == Appointment.Status.CANCELLED) {
            return toDto(appt);
        }

        Appointment.Status prev = appt.getStatus();
        appt.setStatus(Appointment.Status.CANCELLED);
        appointments.save(appt);

        AvailabilitySlot slot = slots.findAndLock(appt.getSlotId()).orElse(null);
        if (slot != null) {
            slot.setCapacity(slot.getCapacity() + 1);
            slots.save(slot);
        }

        // Auto-refund any prior successful payment for this appointment, applying the tiered policy.
        var refunded = paymentService.refundForAppointment(appt.getId(), appt.getSlotStart());
        String note;
        if (refunded == null) {
            note = "Cancelled by user";
        } else if (refunded.refundAmount() != null && refunded.refundAmount().signum() > 0) {
            note = "Cancelled by user — refund " + refunded.refundTxnRef()
                    + " for " + refunded.refundAmount() + " " + refunded.currency()
                    + " (of " + refunded.amount() + " paid)";
        } else {
            note = "Cancelled by user — no refund (within 1h of slot)";
        }

        history.save(AppointmentHistory.builder()
                .appointmentId(appt.getId())
                .fromStatus(prev.name())
                .toStatus(Appointment.Status.CANCELLED.name())
                .note(note)
                .build());

        return toDto(appt);
    }

    @Transactional(readOnly = true)
    public List<AppointmentDto> listForUser(Long userId) {
        return appointments.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public AppointmentDto get(Long userId, Long id) {
        Appointment appt = appointments.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "appointment_not_found"));
        if (!appt.getUserId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "not_your_appointment");
        }
        return toDto(appt);
    }

    @Transactional(readOnly = true)
    public List<HistoryDto> getHistory(Long userId, Long id) {
        Appointment appt = appointments.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "appointment_not_found"));
        if (!appt.getUserId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "not_your_appointment");
        }
        return history.findByAppointmentIdOrderByCreatedAtAsc(id).stream()
                .map(h -> new HistoryDto(h.getFromStatus(), h.getToStatus(), h.getNote(), h.getCreatedAt()))
                .toList();
    }

    /** Internal — called by status webhook after worker completes notification. */
    @Transactional
    public void updateStatus(Long appointmentId, Appointment.Status newStatus, String note) {
        Appointment appt = appointments.findById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "appointment_not_found"));
        if (appt.getStatus() == newStatus) return;
        if (appt.getStatus() == Appointment.Status.CANCELLED) {
            // do not overwrite a user cancel with a late worker confirmation
            return;
        }

        Appointment.Status prev = appt.getStatus();
        appt.setStatus(newStatus);
        appointments.save(appt);
        history.save(AppointmentHistory.builder()
                .appointmentId(appt.getId())
                .fromStatus(prev.name())
                .toStatus(newStatus.name())
                .note(note)
                .build());
    }

    private void publishOutbox(Appointment appt) {
        User user = users.findById(appt.getUserId()).orElseThrow();
        Doctor doctor = doctors.findById(appt.getDoctorId()).orElseThrow();
        try {
            String payload = json.writeValueAsString(Map.of(
                    "appointment_id", appt.getId(),
                    "user_id", appt.getUserId(),
                    "user_email", user.getEmail(),
                    "user_name", user.getFullName(),
                    "doctor_id", appt.getDoctorId(),
                    "doctor_name", doctor.getName(),
                    "slot_start", appt.getSlotStart().toString(),
                    "status", appt.getStatus().name()
            ));
            outbox.save(OutboxEntry.builder()
                    .aggregateType("appointment")
                    .aggregateId(appt.getId())
                    .eventType("appointment.booked.v1")
                    .payload(payload)
                    .build());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize outbox payload", e);
        }
    }

    private AppointmentDto toDto(Appointment a) {
        Doctor doctor = doctors.findById(a.getDoctorId()).orElse(null);
        return new AppointmentDto(
                a.getId(),
                a.getUserId(),
                a.getDoctorId(),
                doctor != null ? doctor.getName() : null,
                doctor != null ? doctor.getConsultationFee() : null,
                "USD",
                a.getSlotId(),
                a.getSlotStart(),
                a.getStatus().name(),
                a.getNotes(),
                a.getCreatedAt(),
                a.getUpdatedAt()
        );
    }
}
