package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseOrderDtls;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface PurchaseOrderDtlsRepository extends JpaRepository<PurchaseOrderDtls, Long> {

    List<PurchaseOrderDtls> findByPurchaseOrderIdOrderByIdAsc(Long purchaseOrderId);

    void deleteByPurchaseOrderId(Long purchaseOrderId);

    @Query("SELECT COALESCE(SUM(d.qty), 0) FROM PurchaseOrderDtls d WHERE d.purchaseReqDtlsId = :prDtlsId AND (d.status IS NULL OR d.status = 1)")
    BigDecimal sumOrderedQtyByPurchaseReqDtlsId(@Param("prDtlsId") Long prDtlsId);

    @Query("SELECT COALESCE(SUM(d.qty), 0) FROM PurchaseOrderDtls d WHERE d.purchaseReqDtlsId = :prDtlsId AND d.id <> :excludeId AND (d.status IS NULL OR d.status = 1)")
    BigDecimal sumOrderedQtyByPurchaseReqDtlsIdExcluding(@Param("prDtlsId") Long prDtlsId, @Param("excludeId") Long excludeId);
}
