package com.slipshelf.warranty.purchase;

import org.springframework.data.jpa.repository.JpaRepository;

interface PurchaseReceiptRepository extends JpaRepository<PurchaseReceipt, Long> {
}
