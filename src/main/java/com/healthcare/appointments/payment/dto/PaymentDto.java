package com.healthcare.appointments.payment.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentDto(
        Long id,
        Long appointmentId,
        BigDecimal amount,
        BigDecimal refundAmount,
        String currency,
        String status,
        String method,
        String txnRef,
        String refundTxnRef,
        Instant paidAt,
        Instant refundedAt,
        Instant createdAt
) {}
