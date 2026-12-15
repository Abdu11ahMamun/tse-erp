package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseCs;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseCsRepository extends JpaRepository<PurchaseCs, Long> {

    long countByBuId(Long buId);

    boolean existsByBuIdAndCsNoIgnoreCase(Long buId, String csNo);

    Optional<PurchaseCs> findByBuIdAndCsNoIgnoreCase(Long buId, String csNo);

    @Query("SELECT c FROM PurchaseCs c WHERE " +
           "(:bgId IS NULL OR c.bgId = :bgId) AND " +
           "(:buId IS NULL OR c.buId = :buId) AND " +
           "(:csNo IS NULL OR LOWER(c.csNo) LIKE LOWER(CONCAT('%', :csNo, '%'))) AND " +
           "(:itemStoreId IS NULL OR c.itemStoreId = :itemStoreId) AND " +
           "(:referenceType IS NULL OR LOWER(c.referenceType) = LOWER(:referenceType)) AND " +
           "(:status IS NULL OR c.status = :status) " +
           "ORDER BY c.id DESC")
    List<PurchaseCs> searchPurchaseCs(
            @Param("bgId") Long bgId,
            @Param("buId") Long buId,
            @Param("csNo") String csNo,
            @Param("itemStoreId") Long itemStoreId,
            @Param("referenceType") String referenceType,
            @Param("status") Integer status);
}
