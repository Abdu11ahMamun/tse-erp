package com.tse.erp.module.hr.repository;

import com.tse.erp.module.hr.entity.DeptDesigMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeptDesigMapRepository extends JpaRepository<DeptDesigMap, Long> {

    List<DeptDesigMap> findAllByOrderByIdDesc();

    List<DeptDesigMap> findByBuIdOrderByIdDesc(Long buId);

    List<DeptDesigMap> findByBuIdAndDeptIdAndDesigId(Long buId, Long deptId, Long desigId);

    boolean existsByBuIdAndDeptIdAndDesigId(Long buId, Long deptId, Long desigId);

    Optional<DeptDesigMap> findFirstByBuIdAndDeptIdAndDesigId(Long buId, Long deptId, Long desigId);

    boolean existsByDeptId(Long deptId);

    boolean existsByDesigId(Long desigId);

    @Query("SELECT m FROM DeptDesigMap m WHERE " +
           "(:bgId IS NULL OR m.bgId = :bgId) AND " +
           "(:buId IS NULL OR m.buId = :buId) AND " +
           "(:deptId IS NULL OR m.deptId = :deptId) AND " +
           "(:desigId IS NULL OR m.desigId = :desigId) AND " +
           "(:status IS NULL OR m.status = :status) " +
           "ORDER BY m.id DESC")
    List<DeptDesigMap> searchMappings(
            @Param("bgId") Long bgId,
            @Param("buId") Long buId,
            @Param("deptId") Long deptId,
            @Param("desigId") Long desigId,
            @Param("status") Integer status);
}
