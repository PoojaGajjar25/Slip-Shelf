package com.slipshelf.warranty.purchase;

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
@Table(name = "reminder_email_jobs")
class ReminderEmailJob {
    enum Status {
        PENDING,
        CANCELLED,
        SENT
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reminder_id", nullable = false, updatable = false)
    private long reminderId;

    @Column(name = "deadline_on", nullable = false, updatable = false)
    private LocalDate deadlineOn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status;

    @Column(name = "queued_at", nullable = false)
    private Instant queuedAt;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    protected ReminderEmailJob() {
    }

    ReminderEmailJob(long reminderId, LocalDate deadlineOn, Instant queuedAt) {
        this.reminderId = reminderId;
        this.deadlineOn = deadlineOn;
        this.queuedAt = queuedAt;
        this.nextAttemptAt = queuedAt;
        this.status = Status.PENDING;
    }

    long reminderId() {
        return reminderId;
    }

    LocalDate deadlineOn() {
        return deadlineOn;
    }

    boolean isReady(Instant now) {
        return status == Status.PENDING && !nextAttemptAt.isAfter(now);
    }

    void cancelIfPending() {
        if (status == Status.PENDING) {
            status = Status.CANCELLED;
            nextAttemptAt = null;
        }
    }

    void requeueIfCancelled(Instant now) {
        if (status == Status.CANCELLED) {
            status = Status.PENDING;
            queuedAt = now;
            nextAttemptAt = now;
        }
    }

    void retryAt(Instant nextAttempt) {
        nextAttemptAt = nextAttempt;
    }

    void markSent(Instant now) {
        status = Status.SENT;
        sentAt = now;
        nextAttemptAt = null;
    }
}
