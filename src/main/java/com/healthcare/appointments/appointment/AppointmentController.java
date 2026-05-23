package com.healthcare.appointments.appointment;

import com.healthcare.appointments.appointment.dto.AppointmentDto;
import com.healthcare.appointments.appointment.dto.BookRequest;
import com.healthcare.appointments.appointment.dto.HistoryDto;
import com.healthcare.appointments.auth.AuthPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Appointments", description = "Book, cancel, list, fetch appointments")
public class AppointmentController {

    private final AppointmentService service;

    @PostMapping
    public AppointmentDto book(@AuthenticationPrincipal AuthPrincipal me,
                                @Valid @RequestBody BookRequest req) {
        return service.book(me.userId(), req);
    }

    @GetMapping
    public List<AppointmentDto> list(@AuthenticationPrincipal AuthPrincipal me) {
        return service.listForUser(me.userId());
    }

    @GetMapping("/{id}")
    public AppointmentDto get(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        return service.get(me.userId(), id);
    }

    @GetMapping("/{id}/history")
    public List<HistoryDto> history(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        return service.getHistory(me.userId(), id);
    }

    @DeleteMapping("/{id}")
    public AppointmentDto cancel(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id) {
        return service.cancel(me.userId(), id);
    }
}
