package com.healthcare.appointments.admin.dto;

import java.time.Instant;

public record DoctorSlotDto(
        Long id,
        Long doctorId,
        Instant slotStart,
        Instant slotEnd,
        Integer capacity,
        boolean booked   // true if any non-cancelled appointment references this slot
) {}
