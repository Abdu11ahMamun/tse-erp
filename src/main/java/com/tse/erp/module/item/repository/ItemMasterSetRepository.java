package com.tse.erp.module.item.repository;

import com.tse.erp.module.item.entity.ItemMasterSet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ItemMasterSetRepository extends JpaRepository<ItemMasterSet, Long> {

    List<ItemMasterSet> findByItemMasterId(Long itemMasterId);

    List<ItemMasterSet> findByItemMasterIdOrderBySortOrderAscIdAsc(Long itemMasterId);

    List<ItemMasterSet> findByBuId(Long buId);

    void deleteByItemMasterId(Long itemMasterId);
}
