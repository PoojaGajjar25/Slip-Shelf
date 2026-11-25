CREATE TABLE purchases (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    item_name VARCHAR(120) NOT NULL,
    merchant VARCHAR(100) NOT NULL,
    merchant_contact_no TEXT,
    purchased_on DATE NOT NULL,
    return_by DATE,
    warranty_until DATE,
    returned BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT purchase_has_deadline CHECK (return_by IS NOT NULL OR warranty_until IS NOT NULL),
    CONSTRAINT purchase_return_date_order CHECK (return_by >= purchased_on),
    CONSTRAINT purchase_warranty_date_order CHECK (warranty_until >= purchased_on)
);
