package com.healthcare.appointments.payment;

import com.healthcare.appointments.appointment.Appointment;
import com.healthcare.appointments.appointment.AppointmentRepository;
import com.healthcare.appointments.common.ApiException;
import com.healthcare.appointments.doctor.Doctor;
import com.healthcare.appointments.doctor.DoctorRepository;
import com.healthcare.appointments.payment.dto.PayRequest;
import com.healthcare.appointments.payment.dto.PaymentDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository payments;
    private final AppointmentRepository appointments;
    private final DoctorRepository doctors;

    /** Charge for an appointment. Idempotent: refuses a second active payment. */
    @Transactional
    public PaymentDto charge(Long userId, Long appointmentId, PayRequest req) {
        Appointment appt = appointments.findById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "appointment_not_found"));
        if (!appt.getUserId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "not_your_appointment");
        }
        if (appt.getStatus() == Appointment.Status.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "appointment_cancelled");
        }

        // already has an active (PENDING/PAID) payment?
        payments.findFirstByAppointmentIdAndStatusIn(appointmentId,
                        List.of(Payment.Status.PENDING, Payment.Status.PAID))
                .ifPresent(p -> { throw new ApiException(HttpStatus.CONFLICT, "already_paid"); });

        Doctor doctor = doctors.findById(appt.getDoctorId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "doctor_not_found"));

        // mock processor (5% transient failure for demo)
        boolean ok = ThreadLocalRandom.current().nextInt(100) >= 5;

        Payment p = Payment.builder()
                .appointmentId(appointmentId)
                .userId(userId)
                .amount(doctor.getConsultationFee())
                .currency("USD")
                .status(ok ? Payment.Status.PAID : Payment.Status.FAILED)
                .method(req.method())
                .txnRef("TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase())
                .failureReason(ok ? null : "Issuer declined (mock)")
                .paidAt(ok ? Instant.now() : null)
                .build();
        try {
            payments.save(p);
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(HttpStatus.CONFLICT, "already_paid");
        }
        log.info("payment.{} appointment={} txn={} amount={} {}",
                ok ? "paid" : "failed", appointmentId, p.getTxnRef(), p.getAmount(), p.getCurrency());
        return toDto(p);
    }

    /** Refund policy (see application.yml -> app.refund.*): tiered by hours until slot. */
    @Value("${app.refund.full-window-hours}")    private int fullWindowHours;
    @Value("${app.refund.partial-window-hours}") private int partialWindowHours;
    @Value("${app.refund.partial-percent}")      private int partialPercent;

    /**
     * Auto-refund hook. Called from AppointmentService.cancel().
     * Returns null if there was nothing paid. Returns a DTO even for 0% refunds
     * so callers can record the policy decision in the audit trail.
     */
    @Transactional
    public PaymentDto refundForAppointment(Long appointmentId, Instant slotStart) {
        Payment paid = payments.findFirstByAppointmentIdAndStatusIn(appointmentId,
                        List.of(Payment.Status.PAID))
                .orElse(null);
        if (paid == null) return null;

        BigDecimal refundAmount = computeRefund(paid.getAmount(), slotStart, Instant.now());

        paid.setStatus(Payment.Status.REFUNDED);
        paid.setRefundAmount(refundAmount);
        paid.setRefundedAt(Instant.now());
        if (refundAmount.signum() > 0) {
            paid.setRefundTxnRef("RFD-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
        }
        payments.save(paid);
        log.info("payment.refunded appointment={} txn={} refundTxn={} refundAmount={} paidAmount={}",
                appointmentId, paid.getTxnRef(), paid.getRefundTxnRef(),
                refundAmount, paid.getAmount());
        return toDto(paid);
    }

    private BigDecimal computeRefund(BigDecimal paid, Instant slotStart, Instant now) {
        long minutesUntilSlot = Duration.between(now, slotStart).toMinutes();
        BigDecimal refund;
        if (minutesUntilSlot >= fullWindowHours * 60L) {
            refund = paid;
        } else if (minutesUntilSlot >= partialWindowHours * 60L) {
            refund = paid.multiply(BigDecimal.valueOf(partialPercent))
                         .divide(BigDecimal.valueOf(100));
        } else {
            refund = BigDecimal.ZERO;
        }
        return refund.setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public PaymentDto latestForAppointment(Long userId, Long appointmentId) {
        Appointment appt = appointments.findById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "appointment_not_found"));
        if (!appt.getUserId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "not_your_appointment");
        }
        return payments.findByAppointmentIdOrderByCreatedAtDesc(appointmentId).stream()
                .findFirst()
                .map(this::toDto)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<PaymentDto> listForUser(Long userId) {
        return payments.findByUserIdOrderByCreatedAtDesc(userId).stream().map(this::toDto).toList();
    }

    private PaymentDto toDto(Payment p) {
        return new PaymentDto(
                p.getId(), p.getAppointmentId(),
                p.getAmount(), p.getRefundAmount(), p.getCurrency(),
                p.getStatus().name(), p.getMethod().name(),
                p.getTxnRef(), p.getRefundTxnRef(),
                p.getPaidAt(), p.getRefundedAt(), p.getCreatedAt()
        );
    }
}
