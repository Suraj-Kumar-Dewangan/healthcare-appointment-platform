package com.healthcare.appointments.appointment.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record AppointmentDto(
        Long id,
        Long userId,
        Long doctorId,
        String doctorName,
        BigDecimal consultationFee,
        String currency,
        Long slotId,
        Instant slotStart,
        String status,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {}
