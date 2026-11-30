CREATE TABLE purchase_receipts (
    purchase_id BIGINT PRIMARY KEY REFERENCES purchases (id) ON DELETE CASCADE,
    storage_key UUID NOT NULL UNIQUE,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(32) NOT NULL CHECK (content_type IN ('application/pdf', 'image/jpeg', 'image/png')),
    size_bytes INTEGER NOT NULL CHECK (size_bytes BETWEEN 1 AND 10485760),
    uploaded_at TIMESTAMPTZ NOT NULL
);
