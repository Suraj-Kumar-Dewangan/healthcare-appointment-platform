package com.healthcare.appointments.payment;

import com.healthcare.appointments.auth.AuthPrincipal;
import com.healthcare.appointments.payment.dto.PayRequest;
import com.healthcare.appointments.payment.dto.PaymentDto;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Payments", description = "Pay for appointments and view payment history")
public class PaymentController {

    private final PaymentService service;

    @PostMapping("/api/appointments/{id}/payment")
    public PaymentDto pay(@AuthenticationPrincipal AuthPrincipal me,
                          @PathVariable("id") Long id,
                          @Valid @RequestBody PayRequest req) {
        return service.charge(me.userId(), id, req);
    }

    @GetMapping("/api/appointments/{id}/payment")
    public PaymentDto latest(@AuthenticationPrincipal AuthPrincipal me,
                              @PathVariable("id") Long id) {
        return service.latestForAppointment(me.userId(), id);
    }

    @GetMapping("/api/payments")
    public List<PaymentDto> list(@AuthenticationPrincipal AuthPrincipal me) {
        return service.listForUser(me.userId());
    }
}
