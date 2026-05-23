package com.healthcare.appointments.slot;

import com.healthcare.appointments.doctor.Doctor;
import com.healthcare.appointments.doctor.DoctorRepository;
import com.healthcare.appointments.slot.dto.SlotDto;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/slots")
@RequiredArgsConstructor
@Tag(name = "Slots", description = "Browse available appointment slots")
public class SlotController {

    private final AvailabilitySlotRepository slots;
    private final DoctorRepository doctors;

    @GetMapping
    public List<SlotDto> available(@RequestParam(required = false) Long doctorId,
                                    @RequestParam(required = false) Instant from,
                                    @RequestParam(required = false) Instant to) {
        Instant fromI = from != null ? from : Instant.now();
        Instant toI = to != null ? to : fromI.plus(14, ChronoUnit.DAYS);

        Map<Long, Doctor> doctorMap = new HashMap<>();
        doctors.findAll().forEach(d -> doctorMap.put(d.getId(), d));

        return slots.findAvailable(fromI, toI, doctorId).stream()
                .map(s -> {
                    Doctor d = doctorMap.get(s.getDoctorId());
                    return new SlotDto(
                            s.getId(),
                            s.getDoctorId(),
                            d != null ? d.getName() : null,
                            d != null ? d.getSpecialty() : null,
                            d != null ? d.getConsultationFee() : null,
                            "USD",
                            s.getSlotStart(),
                            s.getSlotEnd(),
                            s.getCapacity()
                    );
                })
                .toList();
    }
}
