package com.healthcare.appointments.auth;

public record AuthPrincipal(Long userId, String email, String role) {}
