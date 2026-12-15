package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseMrrDtls;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface PurchaseMrrDtlsRepository extends JpaRepository<PurchaseMrrDtls, Long> {

    List<PurchaseMrrDtls> findByPurchaseMrrIdOrderByIdAsc(Long purchaseMrrId);

    void deleteByPurchaseMrrId(Long purchaseMrrId);

    @Query("SELECT COALESCE(SUM(d.qty), 0) FROM PurchaseMrrDtls d WHERE d.purchaseOrderDtlsId = :poDtlsId AND (d.status IS NULL OR d.status = 1)")
    BigDecimal sumReceivedQtyByPurchaseOrderDtlsId(@Param("poDtlsId") Long poDtlsId);

    @Query("SELECT COALESCE(SUM(d.qty), 0) FROM PurchaseMrrDtls d WHERE d.purchaseOrderDtlsId = :poDtlsId AND d.id <> :excludeId AND (d.status IS NULL OR d.status = 1)")
    BigDecimal sumReceivedQtyByPurchaseOrderDtlsIdExcluding(@Param("poDtlsId") Long poDtlsId, @Param("excludeId") Long excludeId);

    @Query("SELECT COALESCE(SUM(d.qty), 0) FROM PurchaseMrrDtls d WHERE d.purchaseOrderDtlsId = :poDtlsId AND d.purchaseMrrId <> :excludeMrId AND (d.status IS NULL OR d.status = 1)")
    BigDecimal sumReceivedQtyByPurchaseOrderDtlsIdExcludingMr(@Param("poDtlsId") Long poDtlsId, @Param("excludeMrId") Long excludeMrId);
}
