-- Refund amount may differ from the original paid amount (tiered cancellation policy).
-- Nullable: only set when a refund decision has been made (status = REFUNDED).
ALTER TABLE payments ADD COLUMN refund_amount NUMERIC(10, 2);
