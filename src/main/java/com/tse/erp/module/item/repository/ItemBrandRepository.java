package com.tse.erp.module.item.repository;

import com.tse.erp.module.item.entity.ItemBrand;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ItemBrandRepository extends JpaRepository<ItemBrand, Long> {

    List<ItemBrand> findByBuIdOrderByBrandNameAsc(Long buId);

    List<ItemBrand> findByBuIdAndStatusOrderByBrandNameAsc(Long buId, Integer status);

    boolean existsByBuIdAndBrandCodeIgnoreCase(Long buId, String brandCode);

    boolean existsByBuIdAndBrandNameIgnoreCase(Long buId, String brandName);

    Optional<ItemBrand> findByBuIdAndBrandCodeIgnoreCase(Long buId, String brandCode);

    Optional<ItemBrand> findByBuIdAndBrandNameIgnoreCase(Long buId, String brandName);

    long countByBuId(Long buId);

    @Query("SELECT b FROM ItemBrand b WHERE " +
           "(:bgId IS NULL OR b.bgId = :bgId) AND " +
           "(:buId IS NULL OR b.buId = :buId) AND " +
           "(:brandName IS NULL OR LOWER(b.brandName) LIKE LOWER(CONCAT('%', :brandName, '%'))) AND " +
           "(:brandCode IS NULL OR LOWER(b.brandCode) LIKE LOWER(CONCAT('%', :brandCode, '%'))) AND " +
           "(:status IS NULL OR b.status = :status) " +
           "ORDER BY b.id DESC")
    List<ItemBrand> searchItemBrands(
            @Param("bgId") Long bgId,
            @Param("buId") Long buId,
            @Param("brandName") String brandName,
            @Param("brandCode") String brandCode,
            @Param("status") Integer status);
}
