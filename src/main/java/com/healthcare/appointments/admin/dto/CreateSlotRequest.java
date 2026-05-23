package com.healthcare.appointments.admin.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record CreateSlotRequest(
        @NotNull Long doctorId,
        @NotNull Instant slotStart,
        @NotNull Instant slotEnd,
        @NotNull @Min(1) Integer capacity
) {}
