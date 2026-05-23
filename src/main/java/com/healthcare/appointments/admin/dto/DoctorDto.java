package com.healthcare.appointments.admin.dto;

import java.math.BigDecimal;

public record DoctorDto(Long id, String name, String specialty, BigDecimal consultationFee) {}
