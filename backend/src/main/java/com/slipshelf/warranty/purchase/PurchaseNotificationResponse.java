package com.slipshelf.warranty.purchase;

import com.slipshelf.warranty.purchase.PurchaseDeadlineResponse.Kind;

import java.time.Instant;
import java.time.LocalDate;

public record PurchaseNotificationResponse(
        long id, long purchaseId, String itemName, Kind kind, LocalDate deadlineOn, Instant deliveredAt
) {
}
