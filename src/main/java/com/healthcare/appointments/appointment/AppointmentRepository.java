package com.healthcare.appointments.appointment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Appointment> findByDoctorIdOrderBySlotStartAsc(Long doctorId);

    long countBySlotIdAndStatusNot(Long slotId, Appointment.Status status);
}
