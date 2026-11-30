package com.slipshelf.warranty.purchase;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "purchases")
public class Purchase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_subject", columnDefinition = "text", updatable = false)
    private String ownerSubject;

    @Column(name = "item_name", nullable = false, length = 120)
    private String itemName;

    @Column(nullable = false, length = 100)
    private String merchant;

    @Column(name = "merchant_contact_no", columnDefinition = "text")
    private String merchantContactNo;

    @Column(name = "purchased_on", nullable = false)
    private LocalDate purchasedOn;

    @Column(name = "return_by")
    private LocalDate returnBy;

    @Column(name = "warranty_until")
    private LocalDate warrantyUntil;

    @Column(nullable = false)
    private boolean returned;

    protected Purchase() {
    }

    Purchase(String ownerSubject, String itemName, String merchant, String merchantContactNo, LocalDate purchasedOn,
             LocalDate returnBy, LocalDate warrantyUntil, boolean returned) {
        this.ownerSubject = Objects.requireNonNull(ownerSubject, "ownerSubject");
        replaceDetails(itemName, merchant, merchantContactNo, purchasedOn, returnBy, warrantyUntil, returned);
    }

    void replaceDetails(String itemName, String merchant, String merchantContactNo, LocalDate purchasedOn,
                        LocalDate returnBy, LocalDate warrantyUntil, boolean returned) {
        this.itemName = itemName;
        this.merchant = merchant;
        this.merchantContactNo = merchantContactNo;
        this.purchasedOn = purchasedOn;
        this.returnBy = returnBy;
        this.warrantyUntil = warrantyUntil;
        this.returned = returned;
    }

    public Long getId() {
        return id;
    }

    String ownerSubject() {
        return ownerSubject;
    }

    public String getItemName() {
        return itemName;
    }

    public String getMerchant() {
        return merchant;
    }

    public String getMerchantContactNo() {
        return merchantContactNo;
    }

    public LocalDate getPurchasedOn() {
        return purchasedOn;
    }

    public LocalDate getReturnBy() {
        return returnBy;
    }

    public LocalDate getWarrantyUntil() {
        return warrantyUntil;
    }

    public boolean isReturned() {
        return returned;
    }
}
