package com.slipshelf.warranty.purchase;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "purchase_receipts")
class PurchaseReceipt {
    @Id
    @Column(name = "purchase_id")
    private Long purchaseId;

    @Column(name = "storage_key", nullable = false)
    private UUID storageKey;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "content_type", nullable = false, length = 32)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private int sizeBytes;

    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt;

    protected PurchaseReceipt() {
    }

    PurchaseReceipt(long purchaseId, UUID storageKey, String fileName, String contentType, int sizeBytes, Instant now) {
        this.purchaseId = purchaseId;
        replace(storageKey, fileName, contentType, sizeBytes, now);
    }

    void replace(UUID key, String name, String type, int size, Instant now) {
        storageKey = key;
        fileName = name;
        contentType = type;
        sizeBytes = size;
        uploadedAt = now;
    }

    UUID storageKey() {
        return storageKey;
    }

    Metadata metadata() {
        return new Metadata(fileName, contentType, sizeBytes, uploadedAt);
    }

    record Metadata(String fileName, String contentType, int sizeBytes, Instant uploadedAt) {
    }
}
