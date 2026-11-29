-- Block purchase writes while removing reminder rows retained by V6.
LOCK TABLE purchases IN SHARE ROW EXCLUSIVE MODE;

DELETE FROM purchase_reminders
WHERE purchase_reference_id IS NULL;

ALTER TABLE purchase_reminders
    DROP COLUMN purchase_reference_id,
    ADD CONSTRAINT purchase_reminders_purchase_id_fkey
        FOREIGN KEY (purchase_id) REFERENCES purchases (id) ON DELETE CASCADE;
