package com.slipshelf.warranty.purchase;

import java.time.LocalDate;

public record PurchaseDeadlineResponse(long purchaseId, String itemName, Kind kind, LocalDate dueOn) {
    public enum Kind {
        RETURN,
        WARRANTY
    }
}
