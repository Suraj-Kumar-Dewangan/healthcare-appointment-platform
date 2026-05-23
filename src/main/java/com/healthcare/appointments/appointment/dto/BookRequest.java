package com.healthcare.appointments.appointment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BookRequest(
        @NotNull Long slotId,
        @Size(max = 1000) String notes
) {}
