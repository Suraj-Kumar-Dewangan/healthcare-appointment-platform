package com.healthcare.appointments.appointment.dto;

import java.time.Instant;

public record HistoryDto(String fromStatus, String toStatus, String note, Instant at) {}
