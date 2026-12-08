package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseOrderSpecDtls;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseOrderSpecDtlsRepository extends JpaRepository<PurchaseOrderSpecDtls, Long> {

    List<PurchaseOrderSpecDtls> findByPurchaseOrderDtlsIdOrderBySlNoAscIdAsc(Long purchaseOrderDtlsId);

    void deleteByPurchaseOrderDtlsId(Long purchaseOrderDtlsId);
}
