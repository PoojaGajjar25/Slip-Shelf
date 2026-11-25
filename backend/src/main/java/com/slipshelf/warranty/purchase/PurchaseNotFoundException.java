package com.slipshelf.warranty.purchase;

class PurchaseNotFoundException extends RuntimeException {
    PurchaseNotFoundException(long id) {
        super("Purchase " + id + " was not found.");
    }
}
