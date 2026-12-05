package com.tse.erp.module.item.repository;

import com.tse.erp.module.item.entity.ItemUom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ItemUomRepository extends JpaRepository<ItemUom, Long> {

    List<ItemUom> findAllByOrderByIdDesc();

    List<ItemUom> findByBuIdOrderByIdDesc(Long buId);

    List<ItemUom> findByBuIdAndUnitNameIgnoreCase(Long buId, String unitName);
}
