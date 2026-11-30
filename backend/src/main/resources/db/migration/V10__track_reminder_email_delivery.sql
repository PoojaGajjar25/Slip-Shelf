ALTER TABLE reminder_email_jobs
    ADD COLUMN next_attempt_at TIMESTAMPTZ,
    ADD COLUMN sent_at TIMESTAMPTZ;

UPDATE reminder_email_jobs
SET next_attempt_at = queued_at
WHERE status = 'PENDING';

ALTER TABLE reminder_email_jobs
    DROP CONSTRAINT reminder_email_jobs_status_check,
    ADD CONSTRAINT reminder_email_jobs_status_check CHECK (status IN ('PENDING', 'CANCELLED', 'SENT')),
    ADD CONSTRAINT reminder_email_jobs_retry_time_check CHECK (
        (status = 'PENDING') = (next_attempt_at IS NOT NULL)
    ),
    ADD CONSTRAINT reminder_email_jobs_sent_time_check CHECK (
        (status = 'SENT') = (sent_at IS NOT NULL)
    );

CREATE INDEX reminder_email_jobs_ready_idx ON reminder_email_jobs (status, next_attempt_at, id);
