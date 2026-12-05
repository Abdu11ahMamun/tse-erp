package com.tse.erp.module.item.repository;

import com.tse.erp.module.item.entity.ItemMasterAttributeRate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ItemMasterAttributeRateRepository extends JpaRepository<ItemMasterAttributeRate, Long> {

    List<ItemMasterAttributeRate> findByItemIdOrderByIdAsc(Long itemId);

    void deleteByItemId(Long itemId);
}
