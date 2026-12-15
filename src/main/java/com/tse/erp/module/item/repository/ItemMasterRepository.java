package com.tse.erp.module.item.repository;

import com.tse.erp.module.item.entity.ItemMaster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ItemMasterRepository extends JpaRepository<ItemMaster, Long> {

    List<ItemMaster> findByBuIdOrderByItemNameAsc(Long buId);

    List<ItemMaster> findByBuIdAndStatusOrderByItemNameAsc(Long buId, Integer status);

    boolean existsByBuIdAndItemNameIgnoreCase(Long buId, String itemName);

    Optional<ItemMaster> findByBuIdAndItemNameIgnoreCase(Long buId, String itemName);

    Optional<ItemMaster> findByAssetNoPreFixIgnoreCase(String assetNoPreFix);

    @Query("SELECT m FROM ItemMaster m WHERE " +
           "(:bgId IS NULL OR m.bgId = :bgId) AND " +
           "(:buId IS NULL OR m.buId = :buId) AND " +
           "(:itemName IS NULL OR LOWER(m.itemName) LIKE LOWER(CONCAT('%', :itemName, '%'))) AND " +
           "(:isAssetItem IS NULL OR m.isAssetItem = :isAssetItem) AND " +
           "(:isSalesItem IS NULL OR m.isSalesItem = :isSalesItem) AND " +
           "(:isImportItem IS NULL OR m.isImportItem = :isImportItem) AND " +
           "(:isSetItem IS NULL OR m.isSetItem = :isSetItem) AND " +
           "(:status IS NULL OR m.status = :status) " +
           "ORDER BY m.id DESC")
    List<ItemMaster> searchItemMasters(
            @Param("bgId") Long bgId,
            @Param("buId") Long buId,
            @Param("itemName") String itemName,
            @Param("isAssetItem") Integer isAssetItem,
            @Param("isSalesItem") Integer isSalesItem,
            @Param("isImportItem") Integer isImportItem,
            @Param("isSetItem") Integer isSetItem,
            @Param("status") Integer status);
}
