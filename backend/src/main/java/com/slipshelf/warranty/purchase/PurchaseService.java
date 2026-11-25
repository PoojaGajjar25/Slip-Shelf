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

    public PurchaseService(PurchaseRepository purchases) {
        this.purchases = purchases;
    }

    public List<PurchaseResponse> listPurchases() {
        return purchases.findAllByOrderByPurchasedOnDescIdDesc().stream()
                .map(PurchaseResponse::from)
                .toList();
    }

    public List<PurchaseDeadlineResponse> listUpcomingDeadlines(LocalDate fromDate) {
        List<PurchaseDeadlineResponse> deadlines = new ArrayList<>();
        for (Purchase purchase : purchases.findPurchasesWithDeadlineOnOrAfter(fromDate)) {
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

    public PurchaseResponse getPurchase(long id) {
        return PurchaseResponse.from(findPurchase(id));
    }

    public PurchaseResponse createPurchase(PurchaseRequest request) {
        validateDeadlines(request.purchasedOn(), request.returnBy(), request.warrantyUntil());

        Purchase purchase = new Purchase(
                request.itemName(),
                request.merchant(),
                request.merchantContactNo(),
                request.purchasedOn(),
                request.returnBy(),
                request.warrantyUntil(),
                Boolean.TRUE.equals(request.returned())
        );
        return PurchaseResponse.from(purchases.save(purchase));
    }

    @Transactional
    public PurchaseResponse updatePurchase(long id, PurchaseRequest request) {
        Purchase purchase = findPurchase(id);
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
        return PurchaseResponse.from(purchase);
    }

    @Transactional
    public void deletePurchase(long id) {
        validatePurchaseId(id);
        if (purchases.deletePurchaseById(id) == 0) {
            throw new PurchaseNotFoundException(id);
        }
    }

    private Purchase findPurchase(long id) {
        validatePurchaseId(id);
        return purchases.findById(id).orElseThrow(() -> new PurchaseNotFoundException(id));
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
