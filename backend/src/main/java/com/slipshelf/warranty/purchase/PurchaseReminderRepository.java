package com.slipshelf.warranty.purchase;

import com.slipshelf.warranty.purchase.PurchaseReminder.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

interface PurchaseReminderRepository extends JpaRepository<PurchaseReminder, Long> {
    List<PurchaseReminder> findAllByPurchaseId(long purchaseId);

    @Query("""
            select new com.slipshelf.warranty.purchase.PurchaseNotificationResponse(
                reminder.id, purchase.id, purchase.itemName,
                reminder.deadlineKind, reminder.deadlineOn, reminder.deliveredAt
            )
            from PurchaseReminder reminder, Purchase purchase
            where purchase.id = reminder.purchaseId
              and purchase.ownerSubject = :ownerSubject
              and reminder.status = :status
              and reminder.deliveredAt is not null
            order by reminder.deliveredAt desc, reminder.id desc
            """)
    List<PurchaseNotificationResponse> findNotificationsForOwner(@Param("ownerSubject") String ownerSubject,
                                                                 @Param("status") Status status);
}
