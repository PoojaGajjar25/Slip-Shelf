package com.slipshelf.warranty.purchase;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping(PurchaseController.PURCHASES_PATH)
public class PurchaseController {
    static final String PURCHASES_PATH = "/api/purchases";

    private final PurchaseService purchaseService;

    public PurchaseController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @GetMapping
    public List<PurchaseResponse> listPurchases() {
        return purchaseService.listPurchases();
    }

    @GetMapping("/{id}")
    public PurchaseResponse getPurchase(@PathVariable("id") long id) {
        return purchaseService.getPurchase(id);
    }

    @PostMapping
    public ResponseEntity<PurchaseResponse> createPurchase(@Valid @RequestBody PurchaseRequest request) {
        PurchaseResponse purchase = purchaseService.createPurchase(request);
        URI location = URI.create(PURCHASES_PATH + "/" + purchase.id());
        return ResponseEntity.created(location).body(purchase);
    }

    @PutMapping("/{id}")
    public PurchaseResponse updatePurchase(@PathVariable("id") long id,
                                           @Valid @RequestBody PurchaseRequest request) {
        return purchaseService.updatePurchase(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePurchase(@PathVariable("id") long id) {
        purchaseService.deletePurchase(id);
    }

    @ExceptionHandler(InvalidPurchaseException.class)
    ProblemDetail handleInvalidPurchase(InvalidPurchaseException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(PurchaseNotFoundException.class)
    ProblemDetail handlePurchaseNotFound(PurchaseNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }
}
