CREATE TABLE purchase_reminders (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    purchase_id BIGINT NOT NULL REFERENCES purchases (id) ON DELETE CASCADE,
    deadline_kind VARCHAR(16) NOT NULL CHECK (deadline_kind IN ('RETURN', 'WARRANTY')),
    deadline_on DATE NOT NULL,
    scheduled_on DATE NOT NULL,
    status VARCHAR(16) NOT NULL CHECK (status IN ('PENDING', 'SENT', 'CANCELLED')),
    CONSTRAINT purchase_reminder_unique_deadline UNIQUE (purchase_id, deadline_kind, deadline_on)
);
