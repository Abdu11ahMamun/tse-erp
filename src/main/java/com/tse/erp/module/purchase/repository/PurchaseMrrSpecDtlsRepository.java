package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseMrrSpecDtls;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseMrrSpecDtlsRepository extends JpaRepository<PurchaseMrrSpecDtls, Long> {

    List<PurchaseMrrSpecDtls> findByPurchaseMrrDtlsIdOrderBySlNoAscIdAsc(Long purchaseMrrDtlsId);

    void deleteByPurchaseMrrDtlsId(Long purchaseMrrDtlsId);
}
