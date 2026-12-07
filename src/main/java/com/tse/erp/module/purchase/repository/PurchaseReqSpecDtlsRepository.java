package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseReqSpecDtls;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseReqSpecDtlsRepository extends JpaRepository<PurchaseReqSpecDtls, Long> {

    List<PurchaseReqSpecDtls> findByPurchaseReqDtlsIdOrderBySlNoAscIdAsc(Long purchaseReqDtlsId);

    void deleteByPurchaseReqDtlsId(Long purchaseReqDtlsId);

    void deleteByPurchaseReqDtlsIdIn(List<Long> purchaseReqDtlsIds);
}
