package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseOrderTermsCondMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseOrderTermsCondMapRepository extends JpaRepository<PurchaseOrderTermsCondMap, Long> {

    List<PurchaseOrderTermsCondMap> findByPurchaseOrderIdOrderBySortOrderAscIdAsc(Long purchaseOrderId);

    void deleteByPurchaseOrderId(Long purchaseOrderId);

    boolean existsByPurchaseOrderIdAndTermConditionCodeIgnoreCase(Long purchaseOrderId, String termConditionCode);

    Optional<PurchaseOrderTermsCondMap> findByPurchaseOrderIdAndTermConditionCodeIgnoreCase(
            Long purchaseOrderId, String termConditionCode);
}
