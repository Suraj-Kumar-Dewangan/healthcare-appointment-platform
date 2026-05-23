package com.healthcare.appointments.slot;

import com.healthcare.appointments.doctor.Doctor;
import com.healthcare.appointments.doctor.DoctorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class SlotRefiller {

    private static final List<LocalTime> DAILY_START_TIMES = List.of(
            LocalTime.of(9, 0),
            LocalTime.of(9, 30),
            LocalTime.of(10, 0),
            LocalTime.of(10, 30),
            LocalTime.of(11, 0),
            LocalTime.of(11, 30)
    );

    private static final String INSERT_SQL = """
            INSERT INTO availability_slots (doctor_id, slot_start, slot_end, capacity)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (doctor_id, slot_start) DO NOTHING
            """;

    private final DoctorRepository doctors;
    private final JdbcTemplate jdbc;

    @Value("${app.slots.horizon-days:14}") private int horizonDays;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        refill();
    }

    @Scheduled(cron = "0 0 0 * * *", zone = "UTC")
    public void refill() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        List<Doctor> doctorList = doctors.findAll();
        if (doctorList.isEmpty()) return;

        List<Object[]> batch = new ArrayList<>(doctorList.size() * horizonDays * DAILY_START_TIMES.size());
        for (Doctor d : doctorList) {
            for (int offset = 0; offset < horizonDays; offset++) {
                LocalDate day = today.plusDays(offset);
                for (LocalTime t : DAILY_START_TIMES) {
                    LocalDateTime start = LocalDateTime.of(day, t);
                    LocalDateTime end = start.plusMinutes(30);
                    batch.add(new Object[]{
                            d.getId(),
                            Timestamp.valueOf(start),
                            Timestamp.valueOf(end),
                            1
                    });
                }
            }
        }

        int[] results = jdbc.batchUpdate(INSERT_SQL, batch);
        int inserted = 0;
        for (int r : results) if (r > 0) inserted += r;
        if (inserted > 0) {
            log.info("SlotRefiller inserted {} new slots in 1 batch (candidates={}, horizon={}d)",
                    inserted, batch.size(), horizonDays);
        }
    }
}
