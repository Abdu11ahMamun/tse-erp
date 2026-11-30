package com.tse.erp.module.item.repository;

import com.tse.erp.module.item.entity.ItemSpecicationMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ItemSpecicationMapRepository extends JpaRepository<ItemSpecicationMap, Long> {

    List<ItemSpecicationMap> findByItemMasterId(Long itemMasterId);

    List<ItemSpecicationMap> findByItemMasterIdOrderBySortOrderAscIdAsc(Long itemMasterId);

    List<ItemSpecicationMap> findByItemMasterIdOrderByIdAsc(Long itemMasterId);

    List<ItemSpecicationMap> findByBuId(Long buId);

    void deleteByItemMasterId(Long itemMasterId);
}
