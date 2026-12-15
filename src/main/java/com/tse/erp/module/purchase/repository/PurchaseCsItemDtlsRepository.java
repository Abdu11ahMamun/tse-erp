package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseCsItemDtls;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface PurchaseCsItemDtlsRepository extends JpaRepository<PurchaseCsItemDtls, Long> {

    List<PurchaseCsItemDtls> findByPurchaseCsIdOrderByIdAsc(Long purchaseCsId);

    void deleteByPurchaseCsId(Long purchaseCsId);

    @Query("SELECT COALESCE(SUM(d.qty), 0) FROM PurchaseCsItemDtls d WHERE d.purchaseReqDtlsId = :prDtlsId AND (d.status IS NULL OR d.status = 1)")
    BigDecimal sumCsQtyByPurchaseReqDtlsId(@Param("prDtlsId") Long prDtlsId);

    @Query("SELECT COALESCE(SUM(d.qty), 0) FROM PurchaseCsItemDtls d WHERE d.purchaseReqDtlsId = :prDtlsId AND d.id <> :excludeId AND (d.status IS NULL OR d.status = 1)")
    BigDecimal sumCsQtyByPurchaseReqDtlsIdExcluding(@Param("prDtlsId") Long prDtlsId, @Param("excludeId") Long excludeId);
}
