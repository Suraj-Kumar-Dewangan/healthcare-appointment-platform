-- Add consultation fee to doctors
ALTER TABLE doctors ADD COLUMN consultation_fee NUMERIC(10, 2) NOT NULL DEFAULT 50.00;

UPDATE doctors SET consultation_fee = 80.00 WHERE specialty = 'Cardiology';
UPDATE doctors SET consultation_fee = 60.00 WHERE specialty = 'Dermatology';
UPDATE doctors SET consultation_fee = 55.00 WHERE specialty = 'Pediatrics';
UPDATE doctors SET consultation_fee = 40.00 WHERE specialty = 'General Practice';

-- Payments table
CREATE TABLE payments (
    id              BIGSERIAL PRIMARY KEY,
    appointment_id  BIGINT       NOT NULL REFERENCES appointments(id),
    user_id         BIGINT       NOT NULL REFERENCES users(id),
    amount          NUMERIC(10, 2) NOT NULL,
    currency        VARCHAR(8)   NOT NULL DEFAULT 'USD',
    status          VARCHAR(32)  NOT NULL,    -- PENDING | PAID | REFUNDED | FAILED
    method          VARCHAR(32)  NOT NULL,    -- CARD | UPI | WALLET
    txn_ref         VARCHAR(128) NOT NULL,
    refund_txn_ref  VARCHAR(128),
    failure_reason  VARCHAR(255),
    paid_at         TIMESTAMP,
    refunded_at     TIMESTAMP,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX idx_payments_user ON payments (user_id);
CREATE INDEX idx_payments_appt ON payments (appointment_id);

-- One active (non-refunded, non-failed) payment per appointment.
CREATE UNIQUE INDEX uq_payment_active_per_appt
    ON payments (appointment_id)
    WHERE status IN ('PENDING', 'PAID');
