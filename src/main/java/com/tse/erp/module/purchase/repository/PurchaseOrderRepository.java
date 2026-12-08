package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    long countByBuId(Long buId);

    boolean existsByBuIdAndPoNoIgnoreCase(Long buId, String poNo);

    Optional<PurchaseOrder> findByBuIdAndPoNoIgnoreCase(Long buId, String poNo);

    @Query("SELECT p FROM PurchaseOrder p WHERE " +
           "(:bgId IS NULL OR p.bgId = :bgId) AND " +
           "(:buId IS NULL OR p.buId = :buId) AND " +
           "(:poNo IS NULL OR LOWER(p.poNo) LIKE LOWER(CONCAT('%', :poNo, '%'))) AND " +
           "(:itemStoreId IS NULL OR p.itemStoreId = :itemStoreId) AND " +
           "(:supplierId IS NULL OR p.supplierId = :supplierId) AND " +
           "(:referenceType IS NULL OR LOWER(p.referenceType) = LOWER(:referenceType)) AND " +
           "(:status IS NULL OR p.status = :status) " +
           "ORDER BY p.id DESC")
    List<PurchaseOrder> searchPurchaseOrders(
            @Param("bgId") Long bgId,
            @Param("buId") Long buId,
            @Param("poNo") String poNo,
            @Param("itemStoreId") Long itemStoreId,
            @Param("supplierId") Long supplierId,
            @Param("referenceType") String referenceType,
            @Param("status") Integer status);
}
