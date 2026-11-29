package com.slipshelf.warranty.purchase;

import com.slipshelf.warranty.purchase.PurchaseDeadlineResponse.Kind;
import com.slipshelf.warranty.purchase.PurchaseReminder.CancellationReason;
import com.slipshelf.warranty.purchase.PurchaseReminder.Status;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
class PurchaseReminderService {
    private static final int LEAD_DAYS = 3;

    private final PurchaseRepository purchases;
    private final PurchaseReminderRepository reminders;
    private final ZoneId deliveryZone;

    PurchaseReminderService(PurchaseRepository purchases, PurchaseReminderRepository reminders,
                            @Value("${app.reminders.zone:Asia/Kolkata}") String deliveryZone) {
        this.purchases = purchases;
        this.reminders = reminders;
        this.deliveryZone = ZoneId.of(deliveryZone);
    }

    @Scheduled(fixedDelayString = "${app.reminders.delivery-delay:PT1M}")
    @Transactional
    public void deliverDueReminders() {
        Instant now = Instant.now();
        LocalDate today = now.atZone(deliveryZone).toLocalDate();
        LocalDate lastDay = today.plusDays(LEAD_DAYS);
        for (Purchase purchase : purchases.findActivePurchasesWithDeadlinesBetween(today, lastDay)) {
            List<PurchaseReminder> existing = reminders.findAllByPurchaseId(purchase.getId());
            for (Kind kind : Kind.values()) {
                LocalDate deadline = deadlineFor(purchase, kind);
                if (deadline != null && !deadline.isBefore(today) && !deadline.isAfter(lastDay)) {
                    deliverReminder(purchase.getId(), kind, deadline, now, existing);
                }
            }
        }
    }

    List<PurchaseNotificationResponse> listNotifications(String ownerSubject) {
        return reminders.findNotificationsForOwner(ownerSubject, Status.SENT);
    }

    // The caller owns the transaction and holds the lock on the purchase row.
    void cancelOutdatedReminders(Purchase purchase) {
        for (PurchaseReminder reminder : reminders.findAllByPurchaseId(purchase.getId())) {
            if (purchase.isReturned()) {
                reminder.cancel(CancellationReason.RETURNED);
                continue;
            }
            LocalDate deadline = deadlineFor(purchase, reminder.deadlineKind());
            if (deadline == null) {
                reminder.cancel(CancellationReason.DEADLINE_REMOVED);
            } else if (!deadline.equals(reminder.deadlineOn())) {
                reminder.cancel(CancellationReason.DEADLINE_CHANGED);
            }
        }
    }

    private void deliverReminder(long purchaseId, Kind kind, LocalDate deadline, Instant now,
                                 List<PurchaseReminder> existing) {
        PurchaseReminder current = existing.stream()
                .filter(reminder -> reminder.deadlineKind() == kind)
                .findFirst().orElse(null);

        if (current == null) {
            reminders.save(new PurchaseReminder(purchaseId, kind, deadline, now));
        } else {
            current.deliver(deadline, now);
        }
    }

    private LocalDate deadlineFor(Purchase purchase, Kind kind) {
        return switch (kind) {
            case RETURN -> purchase.getReturnBy();
            case WARRANTY -> purchase.getWarrantyUntil();
        };
    }
}
