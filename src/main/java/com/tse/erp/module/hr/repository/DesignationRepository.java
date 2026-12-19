package com.tse.erp.module.hr.repository;

import com.tse.erp.module.hr.entity.Designation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface DesignationRepository extends JpaRepository<Designation, Long> {

    List<Designation> findAllByOrderByIdDesc();

    List<Designation> findByBgIdOrderByIdDesc(Long bgId);

    List<Designation> findByBuIdOrderByIdDesc(Long buId);

    List<Designation> findByBgIdAndBuIdOrderByIdDesc(Long bgId, Long buId);

    List<Designation> findByBuIdOrderBySortOrderAscDesignationNameAsc(Long buId);

    List<Designation> findByBuIdAndStatusOrderBySortOrderAscDesignationNameAsc(Long buId, Integer status);

    boolean existsByBuIdAndDesignationNameIgnoreCase(Long buId, String designationName);

    boolean existsByBuIdAndShortNameIgnoreCase(Long buId, String shortName);

    List<Designation> findByBuIdAndDesignationNameIgnoreCase(Long buId, String designationName);

    List<Designation> findByBuIdAndShortNameIgnoreCase(Long buId, String shortName);

    Optional<Designation> findFirstByBuIdAndDesignationNameIgnoreCase(Long buId, String designationName);

    Optional<Designation> findFirstByBuIdAndShortNameIgnoreCase(Long buId, String shortName);

    long countByBuId(Long buId);

    @Query("SELECT COALESCE(MAX(d.sortOrder), 0) FROM Designation d WHERE d.buId = :buId")
    BigDecimal findMaxSortOrderByBuId(@Param("buId") Long buId);

    @Query("SELECT d FROM Designation d WHERE " +
           "(:bgId IS NULL OR d.bgId = :bgId) AND " +
           "(:buId IS NULL OR d.buId = :buId) AND " +
           "(:designationName IS NULL OR LOWER(d.designationName) LIKE LOWER(CONCAT('%', :designationName, '%'))) AND " +
           "(:shortName IS NULL OR LOWER(COALESCE(d.shortName, '')) LIKE LOWER(CONCAT('%', :shortName, '%'))) AND " +
           "(:status IS NULL OR d.status = :status) " +
           "ORDER BY d.id DESC")
    List<Designation> searchDesignations(
            @Param("bgId") Long bgId,
            @Param("buId") Long buId,
            @Param("designationName") String designationName,
            @Param("shortName") String shortName,
            @Param("status") Integer status);
}
