package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseCsItemSuppMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseCsItemSuppMapRepository extends JpaRepository<PurchaseCsItemSuppMap, Long> {

    List<PurchaseCsItemSuppMap> findByPurchaseCsIdOrderByIdAsc(Long purchaseCsId);

    List<PurchaseCsItemSuppMap> findByPurchaseCsItemDtlsIdOrderByIdAsc(Long purchaseCsItemDtlsId);

    List<PurchaseCsItemSuppMap> findByPurchaseCsIdAndPurchaseCsItemDtlsIdOrderByIdAsc(
            Long purchaseCsId, Long purchaseCsItemDtlsId);

    void deleteByPurchaseCsId(Long purchaseCsId);

    void deleteByPurchaseCsItemDtlsId(Long purchaseCsItemDtlsId);

    void deleteByPurchaseCsIdAndPurchaseCsItemDtlsId(Long purchaseCsId, Long purchaseCsItemDtlsId);

    boolean existsByPurchaseCsIdAndItemIdAndSupplierId(Long purchaseCsId, Long itemId, Long supplierId);

    Optional<PurchaseCsItemSuppMap> findByPurchaseCsIdAndItemIdAndSupplierId(
            Long purchaseCsId, Long itemId, Long supplierId);

    Optional<PurchaseCsItemSuppMap> findByPurchaseCsIdAndPurchaseCsItemDtlsIdAndSupplierId(
            Long purchaseCsId, Long purchaseCsItemDtlsId, Long supplierId);
}
