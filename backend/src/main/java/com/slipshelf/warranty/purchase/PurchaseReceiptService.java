package com.slipshelf.warranty.purchase;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;

@Service
class PurchaseReceiptService {
    private static final int MAX_SIZE = 10 * 1024 * 1024;
    private static final byte[] PDF = {'%', 'P', 'D', 'F', '-'};
    private static final byte[] JPEG = {(byte) 0xff, (byte) 0xd8, (byte) 0xff};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0d, 0x0a, 0x1a, 0x0a};

    private final PurchaseRepository purchases;
    private final PurchaseReceiptRepository receipts;
    private final S3ReceiptStore storage;

    PurchaseReceiptService(PurchaseRepository purchases, PurchaseReceiptRepository receipts, S3ReceiptStore storage) {
        this.purchases = purchases;
        this.receipts = receipts;
        this.storage = storage;
    }

    @Transactional
    public PurchaseReceipt.Metadata upload(String ownerSubject, long purchaseId, MultipartFile upload) {
        lockOwnedPurchase(ownerSubject, purchaseId);
        if (upload.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a nonempty receipt file.");
        }
        if (upload.getSize() > MAX_SIZE) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "The receipt must be at most 10 MiB.");
        }

        try {
            byte[] content = upload.getBytes();
            String contentType = contentType(content);
            String fileName = fileName(upload.getOriginalFilename(), contentType);
            UUID key = storage.store(purchaseId, contentType, content);
            Instant now = Instant.now();
            PurchaseReceipt receipt = receipts.findById(purchaseId).orElse(null);
            if (receipt == null) {
                receipt = receipts.save(new PurchaseReceipt(purchaseId, key, fileName, contentType, content.length, now));
            } else {
                storage.deleteAfterCommit(purchaseId, receipt.storageKey());
                receipt.replace(key, fileName, contentType, content.length, now);
            }
            return receipt.metadata();
        } catch (IOException failure) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the receipt.", failure);
        }
    }

    @Transactional
    public Download download(String ownerSubject, long purchaseId) {
        // Hold the same purchase lock as replacement and deletion until the bytes are read.
        lockOwnedPurchase(ownerSubject, purchaseId);
        PurchaseReceipt receipt = receipts.findById(purchaseId).orElseThrow(PurchaseReceiptService::receiptNotFound);
        PurchaseReceipt.Metadata metadata = receipt.metadata();
        return new Download(metadata, storage.read(purchaseId, receipt.storageKey(), metadata.sizeBytes()));
    }

    PurchaseReceipt.Metadata metadata(long purchaseId) {
        return receipts.findById(purchaseId).map(PurchaseReceipt::metadata).orElse(null);
    }

    void deleteReceiptAfterCommit(long purchaseId) {
        receipts.findById(purchaseId)
                .ifPresent(receipt -> storage.deleteAfterCommit(purchaseId, receipt.storageKey()));
    }

    private void lockOwnedPurchase(String ownerSubject, long purchaseId) {
        if (purchaseId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Purchase ID must be greater than zero.");
        }
        purchases.findForUpdateByIdAndOwnerSubject(purchaseId, ownerSubject)
                .orElseThrow(PurchaseReceiptService::receiptNotFound);
    }

    private static ResponseStatusException receiptNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase or receipt unavailable.");
    }

    private static String contentType(byte[] bytes) {
        if (hasSignature(bytes, PDF)) {
            return "application/pdf";
        }
        if (hasSignature(bytes, JPEG)) {
            return "image/jpeg";
        }
        if (hasSignature(bytes, PNG)) {
            return "image/png";
        }
        throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Choose a PDF, JPEG, or PNG receipt.");
    }

    private static boolean hasSignature(byte[] bytes, byte[] signature) {
        return bytes.length >= signature.length
                && Arrays.equals(bytes, 0, signature.length, signature, 0, signature.length);
    }

    private static String fileName(String original, String contentType) {
        String path = original == null ? "" : original.replace('\\', '/');
        String name = path.substring(path.lastIndexOf('/') + 1).replaceAll("\\p{C}", "").strip();
        if (name.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use a shorter receipt filename.");
        }
        if (name.isEmpty() || name.equals(".") || name.equals("..")) {
            return "receipt." + contentType.substring(contentType.indexOf('/') + 1);
        }
        return name;
    }

    record Download(PurchaseReceipt.Metadata metadata, byte[] bytes) {
    }
}
