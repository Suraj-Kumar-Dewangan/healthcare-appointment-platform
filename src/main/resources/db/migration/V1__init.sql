CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(255) NOT NULL,
    role          VARCHAR(32)  NOT NULL DEFAULT 'PATIENT',
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE doctors (
    id        BIGSERIAL PRIMARY KEY,
    name      VARCHAR(255) NOT NULL,
    specialty VARCHAR(128) NOT NULL
);

CREATE TABLE availability_slots (
    id         BIGSERIAL PRIMARY KEY,
    doctor_id  BIGINT       NOT NULL REFERENCES doctors(id),
    slot_start TIMESTAMP    NOT NULL,
    slot_end   TIMESTAMP    NOT NULL,
    capacity   INT          NOT NULL DEFAULT 1,
    version    BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uq_slot_doctor_start UNIQUE (doctor_id, slot_start)
);
CREATE INDEX idx_slots_doctor_start ON availability_slots (doctor_id, slot_start);

CREATE TABLE appointments (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES users(id),
    doctor_id   BIGINT       NOT NULL REFERENCES doctors(id),
    slot_id     BIGINT       NOT NULL REFERENCES availability_slots(id),
    slot_start  TIMESTAMP    NOT NULL,
    status      VARCHAR(32)  NOT NULL,
    notes       VARCHAR(1000),
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
-- Hard guarantee against double-booking an active appointment
CREATE UNIQUE INDEX uq_active_appt_doctor_start
    ON appointments (doctor_id, slot_start)
    WHERE status <> 'CANCELLED';
CREATE INDEX idx_appt_user ON appointments (user_id);

CREATE TABLE appointment_history (
    id             BIGSERIAL PRIMARY KEY,
    appointment_id BIGINT       NOT NULL REFERENCES appointments(id),
    from_status    VARCHAR(32),
    to_status      VARCHAR(32)  NOT NULL,
    note           VARCHAR(500),
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_history_appt ON appointment_history (appointment_id);

CREATE TABLE outbox (
    id             BIGSERIAL PRIMARY KEY,
    aggregate_type VARCHAR(64)  NOT NULL,
    aggregate_id   BIGINT       NOT NULL,
    event_type     VARCHAR(64)  NOT NULL,
    payload        TEXT         NOT NULL,
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at   TIMESTAMP
);
CREATE INDEX idx_outbox_unpublished ON outbox (created_at) WHERE published_at IS NULL;

CREATE TABLE idempotency_keys (
    key             VARCHAR(128) PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    endpoint        VARCHAR(128) NOT NULL,
    response_status INT          NOT NULL,
    response_body   TEXT         NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
