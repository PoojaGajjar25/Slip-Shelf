package com.slipshelf.warranty.purchase;

import com.slipshelf.warranty.purchase.PurchaseDeadlineResponse.Kind;
import com.slipshelf.warranty.purchase.ReminderEmailJobRepository.ReadyJob;
import com.slipshelf.warranty.security.AccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

@Service
@Profile({"local-mail", "ses-mail"})
class ReminderEmailWorker {
    private static final Logger LOG = LoggerFactory.getLogger(ReminderEmailWorker.class);
    private static final int BATCH_SIZE = 25;

    private final ReminderEmailJobRepository emailJobs;
    private final PurchaseReminderRepository reminders;
    private final PurchaseRepository purchases;
    private final AccountService accounts;
    private final ReminderEmailSender mailSender;
    private final TransactionTemplate transactions;
    private final ZoneId deliveryZone;
    private final Duration retryDelay;
    private final String testRecipient;

    ReminderEmailWorker(ReminderEmailJobRepository emailJobs, PurchaseReminderRepository reminders,
                        PurchaseRepository purchases, AccountService accounts, ReminderEmailSender mailSender,
                        PlatformTransactionManager transactionManager,
                        @Value("${app.reminders.zone:Asia/Kolkata}") String deliveryZone,
                        @Value("${app.reminders.email.retry-delay:PT1M}") Duration retryDelay,
                        @Value("${app.reminders.email.test-recipient:}") String testRecipient) {
        this.emailJobs = emailJobs;
        this.reminders = reminders;
        this.purchases = purchases;
        this.accounts = accounts;
        this.mailSender = mailSender;
        this.transactions = new TransactionTemplate(transactionManager);
        this.deliveryZone = ZoneId.of(deliveryZone);
        this.retryDelay = retryDelay;
        this.testRecipient = testRecipient.strip();
    }

    @Scheduled(fixedDelayString = "${app.reminders.email.worker-delay:PT5M}")
    public void deliverQueuedEmails() {
        String ownerSubject = null;
        if (!testRecipient.isEmpty()) {
            ownerSubject = accounts.findSubjectForEmail(testRecipient).orElse(null);
            if (ownerSubject == null) {
                return;
            }
        }
        for (ReadyJob ready : emailJobs.findReadyJobs(ReminderEmailJob.Status.PENDING, Instant.now(), ownerSubject,
                PageRequest.of(0, BATCH_SIZE))) {
            transactions.executeWithoutResult(transaction -> deliver(ready));
        }
    }

    private void deliver(ReadyJob ready) {
        // Purchase edits, the reminder scheduler, and this worker take the same lock first.
        Purchase purchase = purchases.findForUpdateById(ready.getPurchaseId()).orElse(null);
        if (purchase == null) {
            return;
        }
        ReminderEmailJob job = emailJobs.findById(ready.getJobId()).orElse(null);
        Instant now = Instant.now();
        if (job == null || !job.isReady(now)) {
            return;
        }

        LocalDate today = now.atZone(deliveryZone).toLocalDate();
        PurchaseReminder reminder = reminders.findById(job.reminderId()).orElseThrow();
        if (purchase.isReturned() || job.deadlineOn().isBefore(today) || !reminder.isSentFor(job.deadlineOn())) {
            job.cancelIfPending();
            return;
        }

        String recipient = accounts.findEmailForSubject(purchase.ownerSubject()).orElse(null);
        if (recipient == null) {
            job.cancelIfPending();
            return;
        }

        try {
            String kind = reminder.deadlineKind() == Kind.RETURN ? "Return" : "Warranty";
            String subject = kind + " deadline reminder";
            String body = "%s: %s\nDeadline: %s".formatted(kind, purchase.getItemName(), reminder.deadlineOn());
            mailSender.send(recipient, subject, body);
            job.markSent(Instant.now());
        } catch (MailException failure) {
            job.retryAt(Instant.now().plus(retryDelay));
            Throwable cause = failure.getCause() == null ? failure : failure.getCause();
            LOG.warn("Email reminder job {} will retry after {}", ready.getJobId(), cause.getClass().getSimpleName());
        }
    }
}
