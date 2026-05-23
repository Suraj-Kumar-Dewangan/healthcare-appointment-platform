package com.healthcare.appointments.slot;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot, Long> {

    @Query("""
           SELECT s FROM AvailabilitySlot s
           WHERE s.slotStart >= :from AND s.slotStart < :to
             AND (:doctorId IS NULL OR s.doctorId = :doctorId)
             AND s.capacity > 0
           ORDER BY s.slotStart ASC
           """)
    List<AvailabilitySlot> findAvailable(@Param("from") Instant from,
                                          @Param("to") Instant to,
                                          @Param("doctorId") Long doctorId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM AvailabilitySlot s WHERE s.id = :id")
    Optional<AvailabilitySlot> findAndLock(@Param("id") Long id);

    List<AvailabilitySlot> findByDoctorIdOrderBySlotStartAsc(Long doctorId);
}
