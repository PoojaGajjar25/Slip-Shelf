package com.slipshelf.warranty.purchase;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

interface PurchaseRepository extends JpaRepository<Purchase, Long> {
    List<Purchase> findAllByOwnerSubjectOrderByPurchasedOnDescIdDesc(String ownerSubject);

    Optional<Purchase> findByIdAndOwnerSubject(long id, String ownerSubject);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Purchase> findForUpdateByIdAndOwnerSubject(long id, String ownerSubject);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Purchase> findForUpdateById(long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select purchase from Purchase purchase
            where purchase.ownerSubject is not null
              and purchase.returned = false
              and (
                  purchase.returnBy between :today and :lastDay
                  or purchase.warrantyUntil between :today and :lastDay
              )
            order by purchase.id
            """)
    List<Purchase> findActivePurchasesWithDeadlinesBetween(@Param("today") LocalDate today,
                                                           @Param("lastDay") LocalDate lastDay);

    @Query("""
            select purchase from Purchase purchase
            where purchase.ownerSubject = :ownerSubject
              and purchase.returned = false
              and (purchase.returnBy >= :fromDate or purchase.warrantyUntil >= :fromDate)
            """)
    List<Purchase> findPurchasesWithDeadlineOnOrAfter(@Param("ownerSubject") String ownerSubject,
                                                      @Param("fromDate") LocalDate fromDate);

    @Modifying
    @Query("delete from Purchase purchase where purchase.ownerSubject = :ownerSubject and purchase.id = :id")
    int deleteOwnedPurchase(@Param("ownerSubject") String ownerSubject, @Param("id") long id);
}
