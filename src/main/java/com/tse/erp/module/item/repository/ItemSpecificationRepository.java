package com.tse.erp.module.item.repository;

import com.tse.erp.module.item.entity.ItemSpecification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ItemSpecificationRepository extends JpaRepository<ItemSpecification, Long> {

    List<ItemSpecification> findByBuIdOrderBySortOrderAscSpecNameAsc(Long buId);

    List<ItemSpecification> findByBuIdAndStatusOrderBySortOrderAscSpecNameAsc(Long buId, Integer status);

    boolean existsByBuIdAndSpecCodeIgnoreCase(Long buId, String specCode);

    boolean existsByBuIdAndSpacCodeIgnoreCase(Long buId, String spacCode);

    boolean existsByBuIdAndSpecNameIgnoreCase(Long buId, String specName);

    Optional<ItemSpecification> findByBuIdAndSpecCodeIgnoreCase(Long buId, String specCode);

    Optional<ItemSpecification> findByBuIdAndSpacCodeIgnoreCase(Long buId, String spacCode);

    Optional<ItemSpecification> findByBuIdAndSpecNameIgnoreCase(Long buId, String specName);

    long countByBuId(Long buId);

    @Query("SELECT COALESCE(MAX(s.sortOrder), 0) FROM ItemSpecification s WHERE s.buId = :buId")
    java.math.BigDecimal findMaxSortOrderByBuId(@Param("buId") Long buId);

    @Query("SELECT s FROM ItemSpecification s WHERE " +
           "(:bgId IS NULL OR s.bgId = :bgId) AND " +
           "(:buId IS NULL OR s.buId = :buId) AND " +
           "(:specName IS NULL OR LOWER(s.specName) LIKE LOWER(CONCAT('%', :specName, '%'))) AND " +
           "(:specCode IS NULL OR LOWER(s.specCode) LIKE LOWER(CONCAT('%', :specCode, '%')) OR LOWER(s.spacCode) LIKE LOWER(CONCAT('%', :specCode, '%'))) AND " +
           "(:status IS NULL OR s.status = :status) " +
           "ORDER BY s.sortOrder ASC, s.id DESC")
    List<ItemSpecification> searchItemSpecifications(
            @Param("bgId") Long bgId,
            @Param("buId") Long buId,
            @Param("specName") String specName,
            @Param("specCode") String specCode,
            @Param("status") Integer status);
}
