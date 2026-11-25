package com.slipshelf.warranty.purchase;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record PurchaseRequest(
        @NotBlank @Size(max = 120) String itemName,
        @NotBlank @Size(max = 100) String merchant,
        String merchantContactNo,
        @NotNull LocalDate purchasedOn,
        LocalDate returnBy,
        LocalDate warrantyUntil,
        Boolean returned
) {
    public PurchaseRequest {
        itemName = trim(itemName);
        merchant = trim(merchant);
        merchantContactNo = trim(merchantContactNo);
        if (merchantContactNo != null && merchantContactNo.isEmpty()) {
            merchantContactNo = null;
        }
    }

    private static String trim(String value) {
        return value == null ? null : value.strip();
    }
}
