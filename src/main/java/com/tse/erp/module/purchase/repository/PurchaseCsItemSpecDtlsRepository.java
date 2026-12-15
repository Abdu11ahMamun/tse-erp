package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseCsItemSpecDtls;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseCsItemSpecDtlsRepository extends JpaRepository<PurchaseCsItemSpecDtls, Long> {

    List<PurchaseCsItemSpecDtls> findByPurchaseCsItemDtlsIdOrderBySlNoAscIdAsc(Long purchaseCsItemDtlsId);

    void deleteByPurchaseCsItemDtlsId(Long purchaseCsItemDtlsId);
}
