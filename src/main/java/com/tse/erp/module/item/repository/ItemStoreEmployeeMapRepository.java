package com.tse.erp.module.item.repository;

import com.tse.erp.module.item.entity.ItemStoreEmployeeMap;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ItemStoreEmployeeMapRepository extends JpaRepository<ItemStoreEmployeeMap, Long> {

    List<ItemStoreEmployeeMap> findByStoreIdOrderByIdAsc(Long storeId);

    Optional<ItemStoreEmployeeMap> findByStoreIdAndEmployeeId(Long storeId, Long employeeId);

    void deleteByStoreIdAndEmployeeId(Long storeId, Long employeeId);

    void deleteByStoreId(Long storeId);
}
