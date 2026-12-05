package com.tse.erp.module.item.repository;

import com.tse.erp.module.item.entity.ItemMasterSalesRate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ItemMasterSalesRateRepository extends JpaRepository<ItemMasterSalesRate, Long> {

    List<ItemMasterSalesRate> findByItemIdOrderByIdAsc(Long itemId);

    void deleteByItemId(Long itemId);
}
