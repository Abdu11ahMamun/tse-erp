package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseOrderTermsCondMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseOrderTermsCondMapRepository extends JpaRepository<PurchaseOrderTermsCondMap, Long> {

    List<PurchaseOrderTermsCondMap> findByPurchaseOrderIdOrderBySlNoAscIdAsc(Long purchaseOrderId);

    void deleteByPurchaseOrderId(Long purchaseOrderId);
}
