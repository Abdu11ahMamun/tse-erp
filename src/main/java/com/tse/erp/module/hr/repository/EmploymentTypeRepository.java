package com.tse.erp.module.hr.repository;

import com.tse.erp.module.hr.entity.EmploymentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface EmploymentTypeRepository extends JpaRepository<EmploymentType, Long> {

    List<EmploymentType> findAllByOrderBySortOrderAscIdAsc();

    List<EmploymentType> findByBgIdOrderBySortOrderAscIdAsc(Long bgId);

    List<EmploymentType> findByBuIdOrderBySortOrderAscIdAsc(Long buId);

    List<EmploymentType> findByBgIdAndBuIdOrderBySortOrderAscIdAsc(Long bgId, Long buId);

    List<EmploymentType> findByBgIdAndCategoryAndTypeNameIgnoreCase(
            Long bgId, String category, String typeName);

    List<EmploymentType> findByBgIdAndCategoryAndShortNameIgnoreCase(
            Long bgId, String category, String shortName);

    boolean existsByBuIdAndCategoryAndTypeNameIgnoreCase(
            Long buId, String category, String typeName);

    boolean existsByBuIdAndCategoryAndShortNameIgnoreCase(
            Long buId, String category, String shortName);

    Optional<EmploymentType> findFirstByBuIdAndCategoryAndTypeNameIgnoreCase(
            Long buId, String category, String typeName);

    Optional<EmploymentType> findFirstByBuIdAndCategoryAndShortNameIgnoreCase(
            Long buId, String category, String shortName);

    @Query("SELECT COALESCE(MAX(e.sortOrder), 0) FROM EmploymentType e WHERE e.buId = :buId")
    BigDecimal findMaxSortOrderByBuId(@Param("buId") Long buId);

    @Query("SELECT COALESCE(MAX(e.sortOrder), 0) FROM EmploymentType e WHERE e.buId = :buId AND e.category = :category")
    BigDecimal findMaxSortOrderByBuIdAndCategory(@Param("buId") Long buId, @Param("category") String category);

    @Query("SELECT e FROM EmploymentType e WHERE " +
           "(:bgId IS NULL OR e.bgId = :bgId) AND " +
           "(:buId IS NULL OR e.buId = :buId) AND " +
           "(:category IS NULL OR UPPER(e.category) = UPPER(:category)) AND " +
           "(:typeName IS NULL OR LOWER(e.typeName) LIKE LOWER(CONCAT('%', :typeName, '%'))) AND " +
           "(:shortName IS NULL OR LOWER(COALESCE(e.shortName, '')) LIKE LOWER(CONCAT('%', :shortName, '%'))) AND " +
           "(:status IS NULL OR e.status = :status) " +
           "ORDER BY e.sortOrder ASC, e.id ASC")
    List<EmploymentType> searchEmploymentTypes(
            @Param("bgId") Long bgId,
            @Param("buId") Long buId,
            @Param("category") String category,
            @Param("typeName") String typeName,
            @Param("shortName") String shortName,
            @Param("status") Integer status);
}
