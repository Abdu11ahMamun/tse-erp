package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseReq;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseReqRepository extends JpaRepository<PurchaseReq, Long> {

    boolean existsByBuIdAndPrNoIgnoreCase(Long buId, String prNo);

    Optional<PurchaseReq> findByBuIdAndPrNoIgnoreCase(Long buId, String prNo);

    long countByBuId(Long buId);

    @Query("SELECT p FROM PurchaseReq p WHERE " +
           "(:bgId IS NULL OR p.bgId = :bgId) AND " +
           "(:buId IS NULL OR p.buId = :buId) AND " +
           "(:prNo IS NULL OR LOWER(p.prNo) LIKE LOWER(CONCAT('%', :prNo, '%'))) AND " +
           "(:prBy IS NULL OR p.prBy = :prBy) AND " +
           "(:itemStoreId IS NULL OR p.itemStoreId = :itemStoreId) AND " +
           "(:status IS NULL OR p.status = :status) " +
           "ORDER BY p.id DESC")
    List<PurchaseReq> searchPurchaseReqs(
            @Param("bgId") Long bgId,
            @Param("buId") Long buId,
            @Param("prNo") String prNo,
            @Param("prBy") Long prBy,
            @Param("itemStoreId") Long itemStoreId,
            @Param("status") Integer status);
}
