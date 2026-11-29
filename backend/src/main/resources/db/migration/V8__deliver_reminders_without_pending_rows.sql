ALTER TABLE purchase_reminders
    DROP COLUMN scheduled_on;

DELETE FROM purchase_reminders
WHERE status = 'PENDING';

ALTER TABLE purchase_reminders
    DROP CONSTRAINT purchase_reminders_status_check,
    ADD CONSTRAINT purchase_reminders_status_check CHECK (status IN ('SENT', 'CANCELLED'));
