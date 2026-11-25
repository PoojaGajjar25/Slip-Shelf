package com.slipshelf.warranty.purchase;

class InvalidPurchaseException extends RuntimeException {
    InvalidPurchaseException(String message) {
        super(message);
    }
}
