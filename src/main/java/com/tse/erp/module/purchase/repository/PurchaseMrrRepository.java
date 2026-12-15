package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseMrr;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseMrrRepository extends JpaRepository<PurchaseMrr, Long> {

    long countByBuId(Long buId);

    boolean existsByBuIdAndMrNoIgnoreCase(Long buId, String mrNo);

    Optional<PurchaseMrr> findByBuIdAndMrNoIgnoreCase(Long buId, String mrNo);

    @Query("SELECT m FROM PurchaseMrr m WHERE " +
           "(:bgId IS NULL OR m.bgId = :bgId) AND " +
           "(:buId IS NULL OR m.buId = :buId) AND " +
           "(:mrNo IS NULL OR LOWER(m.mrNo) LIKE LOWER(CONCAT('%', :mrNo, '%'))) AND " +
           "(:mrBy IS NULL OR m.mrBy = :mrBy) AND " +
           "(:itemStoreId IS NULL OR m.itemStoreId = :itemStoreId) AND " +
           "(:supplierId IS NULL OR m.supplierId = :supplierId) AND " +
           "(:referenceType IS NULL OR LOWER(m.referenceType) = LOWER(:referenceType)) AND " +
           "(:status IS NULL OR m.status = :status) " +
           "ORDER BY m.id DESC")
    List<PurchaseMrr> searchPurchaseMrrs(
            @Param("bgId") Long bgId,
            @Param("buId") Long buId,
            @Param("mrNo") String mrNo,
            @Param("mrBy") Long mrBy,
            @Param("itemStoreId") Long itemStoreId,
            @Param("supplierId") Long supplierId,
            @Param("referenceType") String referenceType,
            @Param("status") Integer status);
}
