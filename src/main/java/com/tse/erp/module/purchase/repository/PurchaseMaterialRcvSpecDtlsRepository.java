package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseMaterialRcvSpecDtls;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseMaterialRcvSpecDtlsRepository extends JpaRepository<PurchaseMaterialRcvSpecDtls, Long> {

    List<PurchaseMaterialRcvSpecDtls> findByPurchaseMaterialRcvDtlsIdOrderBySlNoAscIdAsc(Long purchaseMaterialRcvDtlsId);

    void deleteByPurchaseMaterialRcvDtlsId(Long purchaseMaterialRcvDtlsId);
}
