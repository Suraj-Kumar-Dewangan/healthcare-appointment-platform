INSERT INTO doctors (name, specialty) VALUES
    ('Dr. Aanya Sharma',      'General Practice'),
    ('Dr. Liam Carter',       'Cardiology'),
    ('Dr. Mei Tanaka',        'Pediatrics'),
    ('Dr. Omar Haddad',       'Dermatology');

-- Two days of 30-min slots for each doctor, 9:00–12:00
INSERT INTO availability_slots (doctor_id, slot_start, slot_end, capacity)
SELECT d.id,
       (date_trunc('day', CURRENT_TIMESTAMP) + (day_offset || ' days')::interval + (minute_offset || ' minutes')::interval),
       (date_trunc('day', CURRENT_TIMESTAMP) + (day_offset || ' days')::interval + ((minute_offset + 30) || ' minutes')::interval),
       1
FROM doctors d
CROSS JOIN (VALUES (1), (2)) AS days(day_offset)
CROSS JOIN (VALUES (540), (570), (600), (630), (660), (690)) AS mins(minute_offset);
