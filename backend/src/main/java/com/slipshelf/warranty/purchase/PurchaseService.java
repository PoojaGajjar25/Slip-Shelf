package com.slipshelf.warranty.purchase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class PurchaseService {
    private static final Comparator<PurchaseDeadlineResponse> DEADLINE_ORDER =
            Comparator.comparing(PurchaseDeadlineResponse::dueOn)
                    .thenComparingLong(PurchaseDeadlineResponse::purchaseId)
                    .thenComparing(PurchaseDeadlineResponse::kind);

    private final PurchaseRepository purchases;
    private final PurchaseReminderService reminders;
    private final PurchaseReceiptService receipts;

    public PurchaseService(PurchaseRepository purchases, PurchaseReminderService reminders,
                           PurchaseReceiptService receipts) {
        this.purchases = purchases;
        this.reminders = reminders;
        this.receipts = receipts;
    }

    public List<PurchaseResponse> listPurchases(String ownerSubject) {
        return purchases.findAllByOwnerSubjectOrderByPurchasedOnDescIdDesc(ownerSubject).stream()
                .map(PurchaseResponse::from)
                .toList();
    }

    public List<PurchaseDeadlineResponse> listUpcomingDeadlines(String ownerSubject, LocalDate fromDate) {
        List<PurchaseDeadlineResponse> deadlines = new ArrayList<>();
        for (Purchase purchase : purchases.findPurchasesWithDeadlineOnOrAfter(ownerSubject, fromDate)) {
            LocalDate returnBy = purchase.getReturnBy();
            if (returnBy != null && !returnBy.isBefore(fromDate)) {
                deadlines.add(new PurchaseDeadlineResponse(
                        purchase.getId(), purchase.getItemName(), PurchaseDeadlineResponse.Kind.RETURN, returnBy));
            }
            LocalDate warrantyUntil = purchase.getWarrantyUntil();
            if (warrantyUntil != null && !warrantyUntil.isBefore(fromDate)) {
                deadlines.add(new PurchaseDeadlineResponse(
                        purchase.getId(), purchase.getItemName(), PurchaseDeadlineResponse.Kind.WARRANTY, warrantyUntil));
            }
        }
        deadlines.sort(DEADLINE_ORDER);
        return deadlines;
    }

    public PurchaseResponse getPurchase(String ownerSubject, long id) {
        Purchase purchase = findPurchase(ownerSubject, id);
        return PurchaseResponse.from(purchase, receipts.metadata(id));
    }

    @Transactional
    public PurchaseResponse createPurchase(String ownerSubject, PurchaseRequest request) {
        validateDeadlines(request.purchasedOn(), request.returnBy(), request.warrantyUntil());

        Purchase purchase = new Purchase(
                ownerSubject,
                request.itemName(),
                request.merchant(),
                request.merchantContactNo(),
                request.purchasedOn(),
                request.returnBy(),
                request.warrantyUntil(),
                Boolean.TRUE.equals(request.returned())
        );
        purchases.save(purchase);
        return PurchaseResponse.from(purchase);
    }

    @Transactional
    public PurchaseResponse updatePurchase(String ownerSubject, long id, PurchaseRequest request) {
        validatePurchaseId(id);
        Purchase purchase = purchases.findForUpdateByIdAndOwnerSubject(id, ownerSubject)
                .orElseThrow(() -> new PurchaseNotFoundException(id));
        if (request.returned() == null) {
            throw new InvalidPurchaseException("Returned status is required when updating a purchase.");
        }
        validateDeadlines(request.purchasedOn(), request.returnBy(), request.warrantyUntil());

        purchase.replaceDetails(
                request.itemName(),
                request.merchant(),
                request.merchantContactNo(),
                request.purchasedOn(),
                request.returnBy(),
                request.warrantyUntil(),
                request.returned()
        );
        reminders.cancelOutdatedReminders(purchase);
        return PurchaseResponse.from(purchase);
    }

    @Transactional
    public void deletePurchase(String ownerSubject, long id) {
        validatePurchaseId(id);
        Purchase purchase = purchases.findForUpdateByIdAndOwnerSubject(id, ownerSubject)
                .orElseThrow(() -> new PurchaseNotFoundException(id));
        receipts.deleteReceiptAfterCommit(id);
        purchases.delete(purchase);
    }

    private Purchase findPurchase(String ownerSubject, long id) {
        validatePurchaseId(id);
        return purchases.findByIdAndOwnerSubject(id, ownerSubject)
                .orElseThrow(() -> new PurchaseNotFoundException(id));
    }

    private void validatePurchaseId(long id) {
        if (id <= 0) {
            throw new InvalidPurchaseException("Purchase ID must be greater than zero.");
        }
    }

    private void validateDeadlines(LocalDate purchasedOn, LocalDate returnBy, LocalDate warrantyUntil) {
        if (returnBy == null && warrantyUntil == null) {
            throw new InvalidPurchaseException("Enter a return deadline or a warranty expiry date.");
        }
        if (returnBy != null && returnBy.isBefore(purchasedOn)) {
            throw new InvalidPurchaseException("The return deadline must be on or after the purchase date.");
        }
        if (warrantyUntil != null && warrantyUntil.isBefore(purchasedOn)) {
            throw new InvalidPurchaseException("The warranty expiry must be on or after the purchase date.");
        }
    }
}
