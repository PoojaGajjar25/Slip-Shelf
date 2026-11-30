package com.slipshelf.warranty.purchase;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

interface ReminderEmailJobRepository extends JpaRepository<ReminderEmailJob, Long> {
    Optional<ReminderEmailJob> findByReminderIdAndDeadlineOn(long reminderId, LocalDate deadlineOn);

    @Query("""
            select job.id as jobId, reminder.purchaseId as purchaseId
            from ReminderEmailJob job, PurchaseReminder reminder, Purchase purchase
            where job.reminderId = reminder.id
              and reminder.purchaseId = purchase.id
              and purchase.ownerSubject = coalesce(:ownerSubject, purchase.ownerSubject)
              and job.status = :status
              and job.nextAttemptAt <= :now
            order by job.nextAttemptAt, job.id
            """)
    List<ReadyJob> findReadyJobs(@Param("status") ReminderEmailJob.Status status,
                                @Param("now") Instant now, @Param("ownerSubject") String ownerSubject, Pageable page);

    interface ReadyJob {
        long getJobId();
        long getPurchaseId();
    }
}
