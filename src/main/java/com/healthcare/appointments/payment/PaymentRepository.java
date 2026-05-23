package com.healthcare.appointments.payment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<Payment> findFirstByAppointmentIdAndStatusIn(Long appointmentId, List<Payment.Status> statuses);

    List<Payment> findByAppointmentIdOrderByCreatedAtDesc(Long appointmentId);
}
