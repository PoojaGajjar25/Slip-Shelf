package com.slipshelf.warranty.purchase;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.time.Duration;
import java.util.UUID;

@Component
class S3ReceiptStore {
    private static final Logger LOG = LoggerFactory.getLogger(S3ReceiptStore.class);

    private final String bucket;
    private final S3Client client;

    S3ReceiptStore(@Value("${app.receipts.bucket}") String bucket, @Value("${app.receipts.region}") String region) {
        this.bucket = bucket.strip();
        this.client = this.bucket.isEmpty() ? null : S3Client.builder()
                .region(Region.of(region))
                .overrideConfiguration(configuration -> configuration.apiCallTimeout(Duration.ofSeconds(10)))
                .build();
    }

    UUID store(long purchaseId, String contentType, byte[] content) {
        S3Client s3 = configuredClient();
        UUID key = UUID.randomUUID();
        String objectKey = objectKey(purchaseId, key);
        // A request timeout can occur after S3 accepted the object.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    delete(s3, objectKey);
                }
            }
        });
        try {
            s3.putObject(request -> request.bucket(bucket).key(objectKey).contentType(contentType),
                    RequestBody.fromBytes(content));
        } catch (SdkException failure) {
            throw storageFailure("upload", objectKey, failure);
        }
        return key;
    }

    byte[] read(long purchaseId, UUID key, int expectedSize) {
        S3Client s3 = configuredClient();
        String objectKey = objectKey(purchaseId, key);
        try (var input = s3.getObject(request -> request.bucket(bucket).key(objectKey))) {
            byte[] content = input.readNBytes(expectedSize + 1);
            if (content.length != expectedSize) {
                input.abort();
                throw new IOException("Receipt size differs from its metadata.");
            }
            return content;
        } catch (NoSuchKeyException missing) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase or receipt unavailable.", missing);
        } catch (SdkException | IOException failure) {
            throw storageFailure("download", objectKey, failure);
        }
    }

    void deleteAfterCommit(long purchaseId, UUID key) {
        S3Client s3 = configuredClient();
        String objectKey = objectKey(purchaseId, key);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                delete(s3, objectKey);
            }
        });
    }

    private void delete(S3Client s3, String objectKey) {
        try {
            s3.deleteObject(request -> request.bucket(bucket).key(objectKey));
        } catch (SdkException failure) {
            LOG.warn("Could not remove receipt object {} from S3 ({})", objectKey, errorCode(failure));
        }
    }

    private S3Client configuredClient() {
        if (client == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Set WARRANTY_RECEIPT_BUCKET to enable receipt storage.");
        }
        return client;
    }

    private ResponseStatusException storageFailure(String action, String objectKey, Exception failure) {
        LOG.warn("S3 receipt {} failed for {} ({})", action, objectKey, errorCode(failure));
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Receipt " + action + " failed.", failure);
    }

    private static String errorCode(Exception failure) {
        if (failure instanceof S3Exception error && error.awsErrorDetails() != null) {
            return error.awsErrorDetails().errorCode();
        }
        return failure.getClass().getSimpleName();
    }

    private static String objectKey(long purchaseId, UUID key) {
        return "receipts/" + purchaseId + "/" + key;
    }

    @PreDestroy
    void close() {
        if (client != null) {
            client.close();
        }
    }
}
