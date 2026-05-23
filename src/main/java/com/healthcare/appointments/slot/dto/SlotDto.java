package com.healthcare.appointments.slot.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record SlotDto(
        Long id,
        Long doctorId,
        String doctorName,
        String specialty,
        BigDecimal consultationFee,
        String currency,
        Instant slotStart,
        Instant slotEnd,
        Integer capacity
) {}
