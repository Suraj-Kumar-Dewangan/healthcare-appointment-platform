package com.healthcare.appointments.admin;

import com.healthcare.appointments.admin.dto.CreateSlotRequest;
import com.healthcare.appointments.admin.dto.DoctorDto;
import com.healthcare.appointments.admin.dto.DoctorSlotDto;
import com.healthcare.appointments.appointment.Appointment;
import com.healthcare.appointments.appointment.AppointmentRepository;
import com.healthcare.appointments.appointment.dto.AppointmentDto;
import com.healthcare.appointments.common.ApiException;
import com.healthcare.appointments.doctor.Doctor;
import com.healthcare.appointments.doctor.DoctorRepository;
import com.healthcare.appointments.slot.AvailabilitySlot;
import com.healthcare.appointments.slot.AvailabilitySlotRepository;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Doctor / clinic-admin endpoints — list doctors, manage availability slots.
 *
 * <p>For brevity this is JWT-only; in production these would be gated by
 * {@code @PreAuthorize("hasRole('DOCTOR')")} or {@code 'ADMIN'} once the
 * role-claim is wired into the security filter.
 */
@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Admin", description = "Doctor and slot management")
public class AdminController {

    private final DoctorRepository doctors;
    private final AvailabilitySlotRepository slots;
    private final AppointmentRepository appointments;

    /** Public-ish: anyone signed in can browse doctors (used by the portal dropdown). */
    @GetMapping("/api/doctors")
    public List<DoctorDto> listDoctors() {
        return doctors.findAll().stream()
                .map(d -> new DoctorDto(d.getId(), d.getName(), d.getSpecialty(), d.getConsultationFee()))
                .toList();
    }

    @GetMapping("/api/admin/doctors/{id}/slots")
    public List<DoctorSlotDto> doctorSlots(@PathVariable Long id) {
        return slots.findByDoctorIdOrderBySlotStartAsc(id).stream()
                .map(s -> new DoctorSlotDto(
                        s.getId(), s.getDoctorId(),
                        s.getSlotStart(), s.getSlotEnd(),
                        s.getCapacity(),
                        appointments.countBySlotIdAndStatusNot(s.getId(), Appointment.Status.CANCELLED) > 0
                ))
                .toList();
    }

    @GetMapping("/api/admin/doctors/{id}/appointments")
    public List<AppointmentDto> doctorAppointments(@PathVariable Long id) {
        Doctor doctor = doctors.findById(id).orElse(null);
        return appointments.findByDoctorIdOrderBySlotStartAsc(id).stream()
                .map(a -> new AppointmentDto(
                        a.getId(), a.getUserId(),
                        a.getDoctorId(),
                        doctor != null ? doctor.getName() : null,
                        doctor != null ? doctor.getConsultationFee() : null,
                        "USD",
                        a.getSlotId(), a.getSlotStart(),
                        a.getStatus().name(), a.getNotes(),
                        a.getCreatedAt(), a.getUpdatedAt()))
                .toList();
    }

    @PostMapping("/api/admin/slots")
    public DoctorSlotDto createSlot(@Valid @RequestBody CreateSlotRequest req) {
        doctors.findById(req.doctorId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "doctor_not_found"));
        if (!req.slotEnd().isAfter(req.slotStart())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_time_range");
        }
        AvailabilitySlot s = AvailabilitySlot.builder()
                .doctorId(req.doctorId())
                .slotStart(req.slotStart())
                .slotEnd(req.slotEnd())
                .capacity(req.capacity())
                .build();
        try {
            slots.save(s);
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(HttpStatus.CONFLICT, "slot_already_exists");
        }
        return new DoctorSlotDto(s.getId(), s.getDoctorId(), s.getSlotStart(), s.getSlotEnd(), s.getCapacity(), false);
    }

    @DeleteMapping("/api/admin/slots/{id}")
    public ResponseEntity<Void> deleteSlot(@PathVariable Long id) {
        AvailabilitySlot s = slots.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "slot_not_found"));
        long active = appointments.countBySlotIdAndStatusNot(id, Appointment.Status.CANCELLED);
        if (active > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "slot_has_appointments");
        }
        slots.delete(s);
        return ResponseEntity.noContent().build();
    }
}
