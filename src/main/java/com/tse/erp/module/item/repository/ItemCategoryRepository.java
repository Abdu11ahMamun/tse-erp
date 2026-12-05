package com.tse.erp.module.item.repository;

import com.tse.erp.module.item.entity.ItemCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ItemCategoryRepository extends JpaRepository<ItemCategory, Long> {

    List<ItemCategory> findByBuIdOrderByCategoryNameAsc(Long buId);

    List<ItemCategory> findByBuIdAndStatusOrderByCategoryNameAsc(Long buId, Integer status);

    boolean existsByBuIdAndCategoryCodeIgnoreCase(Long buId, String categoryCode);

    boolean existsByBuIdAndCategoryNameIgnoreCase(Long buId, String categoryName);

    Optional<ItemCategory> findByBuIdAndCategoryCodeIgnoreCase(Long buId, String categoryCode);

    Optional<ItemCategory> findByBuIdAndCategoryNameIgnoreCase(Long buId, String categoryName);

    long countByBuId(Long buId);

    @Query("SELECT c FROM ItemCategory c WHERE " +
           "(:bgId IS NULL OR c.bgId = :bgId) AND " +
           "(:buId IS NULL OR c.buId = :buId) AND " +
           "(:categoryName IS NULL OR LOWER(c.categoryName) LIKE LOWER(CONCAT('%', :categoryName, '%'))) AND " +
           "(:categoryCode IS NULL OR LOWER(c.categoryCode) LIKE LOWER(CONCAT('%', :categoryCode, '%'))) AND " +
           "(:status IS NULL OR c.status = :status) " +
           "ORDER BY c.id DESC")
    List<ItemCategory> searchItemCategories(
            @Param("bgId") Long bgId,
            @Param("buId") Long buId,
            @Param("categoryName") String categoryName,
            @Param("categoryCode") String categoryCode,
            @Param("status") Integer status);
}
