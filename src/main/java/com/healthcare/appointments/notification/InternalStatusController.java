package com.healthcare.appointments.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.healthcare.appointments.appointment.Appointment;
import com.healthcare.appointments.appointment.AppointmentService;
import com.healthcare.appointments.common.ApiException;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/internal/appointments")
@RequiredArgsConstructor
@Tag(name = "Internal", description = "HMAC-protected service-to-service endpoints")
public class InternalStatusController {

    private final AppointmentService service;
    private final HmacVerifier hmac;
    private final ObjectMapper json;

    @PatchMapping("/{id}/status")
    public ResponseEntity<Void> updateStatus(@PathVariable Long id,
                                              @RequestHeader(value = "X-Worker-Signature", required = false) String sig,
                                              HttpServletRequest req) throws Exception {
        String raw = new String(req.getInputStream().readAllBytes());
        if (!hmac.verify(raw, sig)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "bad_signature");
        }
        Map<String, Object> body = json.readValue(raw, Map.class);
        String status = (String) body.get("status");
        String note = (String) body.getOrDefault("note", "Updated by worker");
        Appointment.Status newStatus;
        try {
            newStatus = Appointment.Status.valueOf(status);
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "invalid_status");
        }
        service.updateStatus(id, newStatus, note);
        return ResponseEntity.noContent().build();
    }
}
