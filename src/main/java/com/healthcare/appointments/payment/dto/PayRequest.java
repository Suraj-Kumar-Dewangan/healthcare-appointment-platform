package com.healthcare.appointments.payment.dto;

import com.healthcare.appointments.payment.Payment;
import jakarta.validation.constraints.NotNull;

public record PayRequest(
        @NotNull Payment.Method method,
        String card_last4   // mock: just stored in failure_reason-style metadata for the receipt
) {}
