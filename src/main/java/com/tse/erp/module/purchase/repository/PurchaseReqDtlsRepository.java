package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseReqDtls;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseReqDtlsRepository extends JpaRepository<PurchaseReqDtls, Long> {

    List<PurchaseReqDtls> findByPurchaseReqIdOrderByIdAsc(Long purchaseReqId);

    void deleteByPurchaseReqId(Long purchaseReqId);
}
