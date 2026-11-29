package com.slipshelf.warranty.purchase;

import com.slipshelf.warranty.purchase.PurchaseDeadlineResponse.Kind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "purchase_reminders")
class PurchaseReminder {
    enum Status {
        SENT,
        CANCELLED
    }

    enum CancellationReason {
        RETURNED("Returned"),
        DEADLINE_REMOVED("Deadline Removed"),
        DEADLINE_CHANGED("Deadline Changed");

        private final String label;

        CancellationReason(String label) {
            this.label = label;
        }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "purchase_id", nullable = false)
    private long purchaseId;

    @Enumerated(EnumType.STRING)
    @Column(name = "deadline_kind", nullable = false, length = 16)
    private Kind deadlineKind;

    @Column(name = "deadline_on", nullable = false)
    private LocalDate deadlineOn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "reason_for_cancellation", length = 32)
    private String reasonForCancellation;

    protected PurchaseReminder() {
    }

    PurchaseReminder(long purchaseId, Kind deadlineKind, LocalDate deadlineOn, Instant deliveredAt) {
        this.purchaseId = purchaseId;
        this.deadlineKind = deadlineKind;
        deliver(deadlineOn, deliveredAt);
    }

    Kind deadlineKind() {
        return deadlineKind;
    }

    LocalDate deadlineOn() {
        return deadlineOn;
    }

    void cancel(CancellationReason reason) {
        if (status != Status.CANCELLED) {
            status = Status.CANCELLED;
            reasonForCancellation = reason.label;
        }
    }

    void deliver(LocalDate deadline, Instant now) {
        if (status != Status.SENT || !deadline.equals(deadlineOn)) {
            deadlineOn = deadline;
            status = Status.SENT;
            deliveredAt = now;
            reasonForCancellation = null;
        }
    }
}
