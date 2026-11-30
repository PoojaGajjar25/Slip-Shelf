CREATE TABLE reminder_email_jobs (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reminder_id BIGINT NOT NULL REFERENCES purchase_reminders (id) ON DELETE CASCADE,
    deadline_on DATE NOT NULL,
    status VARCHAR(16) NOT NULL CHECK (status IN ('PENDING', 'CANCELLED')),
    queued_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT reminder_email_job_unique_deadline UNIQUE (reminder_id, deadline_on)
);
