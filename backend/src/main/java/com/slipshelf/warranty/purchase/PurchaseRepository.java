package com.slipshelf.warranty.purchase;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

interface PurchaseRepository extends JpaRepository<Purchase, Long> {
    List<Purchase> findAllByOrderByPurchasedOnDescIdDesc();

    @Query("""
            select purchase from Purchase purchase
            where purchase.returned = false
              and (purchase.returnBy >= :fromDate or purchase.warrantyUntil >= :fromDate)
            """)
    List<Purchase> findPurchasesWithDeadlineOnOrAfter(@Param("fromDate") LocalDate fromDate);

    @Modifying
    @Query("delete from Purchase purchase where purchase.id = :id")
    int deletePurchaseById(@Param("id") long id);
}
