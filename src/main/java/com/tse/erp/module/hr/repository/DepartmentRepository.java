package com.tse.erp.module.hr.repository;

import com.tse.erp.module.hr.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long> {

    List<Department> findAllByOrderByIdDesc();

    List<Department> findByBgIdOrderByIdDesc(Long bgId);

    List<Department> findByBuIdOrderByIdDesc(Long buId);

    List<Department> findByBgIdAndBuIdOrderByIdDesc(Long bgId, Long buId);

    List<Department> findByBuIdOrderBySortOrderAscDepartmentNameAsc(Long buId);

    List<Department> findByBuIdAndStatusOrderBySortOrderAscDepartmentNameAsc(Long buId, Integer status);

    boolean existsByBuIdAndDepartmentNameIgnoreCase(Long buId, String departmentName);

    boolean existsByBuIdAndShortNameIgnoreCase(Long buId, String shortName);

    List<Department> findByBuIdAndDepartmentNameIgnoreCase(Long buId, String departmentName);

    List<Department> findByBuIdAndShortNameIgnoreCase(Long buId, String shortName);

    Optional<Department> findFirstByBuIdAndDepartmentNameIgnoreCase(Long buId, String departmentName);

    Optional<Department> findFirstByBuIdAndShortNameIgnoreCase(Long buId, String shortName);

    long countByBuId(Long buId);

    @Query("SELECT COALESCE(MAX(d.sortOrder), 0) FROM Department d WHERE d.buId = :buId")
    BigDecimal findMaxSortOrderByBuId(@Param("buId") Long buId);

    @Query("SELECT d FROM Department d WHERE " +
           "(:bgId IS NULL OR d.bgId = :bgId) AND " +
           "(:buId IS NULL OR d.buId = :buId) AND " +
           "(:departmentName IS NULL OR LOWER(d.departmentName) LIKE LOWER(CONCAT('%', :departmentName, '%'))) AND " +
           "(:shortName IS NULL OR LOWER(COALESCE(d.shortName, '')) LIKE LOWER(CONCAT('%', :shortName, '%'))) AND " +
           "(:status IS NULL OR d.status = :status) " +
           "ORDER BY d.id DESC")
    List<Department> searchDepartments(
            @Param("bgId") Long bgId,
            @Param("buId") Long buId,
            @Param("departmentName") String departmentName,
            @Param("shortName") String shortName,
            @Param("status") Integer status);
}
