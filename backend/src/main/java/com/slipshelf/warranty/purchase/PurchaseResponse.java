package com.slipshelf.warranty.purchase;

import java.time.LocalDate;

public record PurchaseResponse(
        Long id,
        String itemName,
        String merchant,
        String merchantContactNo,
        LocalDate purchasedOn,
        LocalDate returnBy,
        LocalDate warrantyUntil,
        boolean returned
) {
    static PurchaseResponse from(Purchase purchase) {
        return new PurchaseResponse(
                purchase.getId(),
                purchase.getItemName(),
                purchase.getMerchant(),
                purchase.getMerchantContactNo(),
                purchase.getPurchasedOn(),
                purchase.getReturnBy(),
                purchase.getWarrantyUntil(),
                purchase.isReturned()
        );
    }
}
