package com.tse.erp.module.purchase.repository;

import com.tse.erp.module.purchase.entity.PurchaseOrderTermsCond;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PurchaseOrderTermsCondRepository extends JpaRepository<PurchaseOrderTermsCond, Long> {

    boolean existsByBuIdAndTermConditionCodeIgnoreCase(Long buId, String termConditionCode);

    Optional<PurchaseOrderTermsCond> findByBuIdAndTermConditionCodeIgnoreCase(Long buId, String termConditionCode);

    @Query("SELECT COALESCE(MAX(t.sortOrder), 0) FROM PurchaseOrderTermsCond t WHERE t.buId = :buId")
    Integer findMaxSortOrderByBuId(@Param("buId") Long buId);

    @Query("SELECT t FROM PurchaseOrderTermsCond t WHERE " +
           "(:bgId IS NULL OR t.bgId = :bgId) AND " +
           "(:buId IS NULL OR t.buId = :buId) AND " +
           "(:code IS NULL OR LOWER(t.termConditionCode) LIKE LOWER(CONCAT('%', :code, '%'))) AND " +
           "(:termCondition IS NULL OR LOWER(t.termCondition) LIKE LOWER(CONCAT('%', :termCondition, '%'))) AND " +
           "(:status IS NULL OR t.status = :status) " +
           "ORDER BY t.sortOrder ASC, t.id DESC")
    List<PurchaseOrderTermsCond> searchTermsCond(
            @Param("bgId") Long bgId,
            @Param("buId") Long buId,
            @Param("code") String code,
            @Param("termCondition") String termCondition,
            @Param("status") Integer status);
}
