ALTER TABLE purchase_reminders
    ADD COLUMN reason_for_cancellation VARCHAR(32),
    ADD COLUMN purchase_reference_id BIGINT;

-- Prefer the reminder for the current deadline. Otherwise keep the most recent row.
WITH ranked_reminders AS (
    SELECT reminder.id,
           ROW_NUMBER() OVER (
               PARTITION BY reminder.purchase_id, reminder.deadline_kind
               ORDER BY (
                   reminder.deadline_on IS NOT DISTINCT FROM
                   CASE reminder.deadline_kind
                       WHEN 'RETURN' THEN purchase.return_by
                       ELSE purchase.warranty_until
                   END
               ) DESC, reminder.id DESC
           ) AS position
    FROM purchase_reminders reminder
    JOIN purchases purchase ON purchase.id = reminder.purchase_id
)
DELETE FROM purchase_reminders reminder
USING ranked_reminders ranked
WHERE reminder.id = ranked.id AND ranked.position > 1;

UPDATE purchase_reminders reminder
SET purchase_reference_id = purchase.id,
    reason_for_cancellation = CASE
        WHEN purchase.returned THEN 'Returned'
        WHEN reminder.deadline_kind = 'RETURN' AND purchase.return_by IS NULL THEN 'Deadline Removed'
        WHEN reminder.deadline_kind = 'WARRANTY' AND purchase.warranty_until IS NULL THEN 'Deadline Removed'
        WHEN reminder.status = 'CANCELLED' THEN 'Unknown'
    END
FROM purchases purchase
WHERE purchase.id = reminder.purchase_id;

UPDATE purchase_reminders
SET status = 'CANCELLED'
WHERE reason_for_cancellation IS NOT NULL;

-- Reuse the surviving row when its date differs from the active purchase deadline.
WITH current_deadlines AS (
    SELECT reminder.id,
           CASE reminder.deadline_kind
               WHEN 'RETURN' THEN purchase.return_by
               ELSE purchase.warranty_until
           END AS deadline_on
    FROM purchase_reminders reminder
    JOIN purchases purchase ON purchase.id = reminder.purchase_id
    WHERE purchase.returned = FALSE
)
UPDATE purchase_reminders reminder
SET deadline_on = current_deadline.deadline_on,
    scheduled_on = current_deadline.deadline_on - 3,
    status = 'PENDING',
    delivered_at = NULL,
    reason_for_cancellation = NULL
FROM current_deadlines current_deadline
WHERE reminder.id = current_deadline.id
  AND current_deadline.deadline_on IS NOT NULL
  AND reminder.deadline_on <> current_deadline.deadline_on;

-- The live reference is cleared on deletion. The original purchase ID stays on the reminder.
ALTER TABLE purchase_reminders
    DROP CONSTRAINT IF EXISTS purchase_reminders_purchase_id_fkey,
    DROP CONSTRAINT IF EXISTS purchase_reminder_unique_deadline,
    DROP CONSTRAINT IF EXISTS purchase_reminder_unique_kind,
    ADD CONSTRAINT purchase_reminder_unique_kind UNIQUE (purchase_id, deadline_kind),
    ADD CONSTRAINT purchase_reminder_live_purchase_fkey
        FOREIGN KEY (purchase_reference_id) REFERENCES purchases (id) ON DELETE SET NULL,
    ADD CONSTRAINT purchase_reminder_live_purchase_matches CHECK (purchase_reference_id = purchase_id),
    ADD CONSTRAINT purchase_reminder_unlinked_cancelled CHECK (
        purchase_reference_id IS NOT NULL OR status = 'CANCELLED'
    ),
    ADD CONSTRAINT purchase_reminder_cancellation_reason CHECK (
        (status = 'CANCELLED') = (reason_for_cancellation IS NOT NULL)
    );

CREATE INDEX purchase_reminder_live_purchase_idx ON purchase_reminders (purchase_reference_id);
