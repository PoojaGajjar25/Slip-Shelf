ALTER TABLE purchases ADD COLUMN owner_subject TEXT;

CREATE INDEX purchases_owner_purchase_order_idx
    ON purchases (owner_subject, purchased_on DESC, id DESC)
    WHERE owner_subject IS NOT NULL;
