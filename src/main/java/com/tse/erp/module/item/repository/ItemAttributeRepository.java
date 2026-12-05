package com.tse.erp.module.item.repository;

import com.tse.erp.module.item.entity.ItemAttribute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ItemAttributeRepository extends JpaRepository<ItemAttribute, Long> {

    List<ItemAttribute> findByBuIdOrderByAttributeNameAsc(Long buId);

    List<ItemAttribute> findByBuIdAndStatusOrderByAttributeNameAsc(Long buId, Integer status);

    boolean existsByBuIdAndAttributeCodeIgnoreCase(Long buId, String attributeCode);

    boolean existsByBuIdAndAttributeNameIgnoreCase(Long buId, String attributeName);

    Optional<ItemAttribute> findByBuIdAndAttributeCodeIgnoreCase(Long buId, String attributeCode);

    Optional<ItemAttribute> findByBuIdAndAttributeNameIgnoreCase(Long buId, String attributeName);

    long countByBuId(Long buId);

    @Query("SELECT a FROM ItemAttribute a WHERE " +
           "(:bgId IS NULL OR a.bgId = :bgId) AND " +
           "(:buId IS NULL OR a.buId = :buId) AND " +
           "(:attributeName IS NULL OR LOWER(a.attributeName) LIKE LOWER(CONCAT('%', :attributeName, '%'))) AND " +
           "(:attributeCode IS NULL OR LOWER(a.attributeCode) LIKE LOWER(CONCAT('%', :attributeCode, '%'))) AND " +
           "(:status IS NULL OR a.status = :status) " +
           "ORDER BY a.id DESC")
    List<ItemAttribute> searchItemAttributes(
            @Param("bgId") Long bgId,
            @Param("buId") Long buId,
            @Param("attributeName") String attributeName,
            @Param("attributeCode") String attributeCode,
            @Param("status") Integer status);
}
