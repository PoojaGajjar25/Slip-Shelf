package com.slipshelf.warranty.purchase;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;

public record PurchaseResponse(
        Long id,
        String itemName,
        String merchant,
        String merchantContactNo,
        LocalDate purchasedOn,
        LocalDate returnBy,
        LocalDate warrantyUntil,
        boolean returned,
        @JsonInclude(JsonInclude.Include.NON_NULL) PurchaseReceipt.Metadata receipt
) {
    static PurchaseResponse from(Purchase purchase) {
        return from(purchase, null);
    }

    static PurchaseResponse from(Purchase purchase, PurchaseReceipt.Metadata receipt) {
        return new PurchaseResponse(
                purchase.getId(),
                purchase.getItemName(),
                purchase.getMerchant(),
                purchase.getMerchantContactNo(),
                purchase.getPurchasedOn(),
                purchase.getReturnBy(),
                purchase.getWarrantyUntil(),
                purchase.isReturned(),
                receipt
        );
    }
}
