package com.tse.erp.module.asset.repository;

import com.tse.erp.module.asset.entity.AssetAllocationHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssetAllocationHistoryRepository extends JpaRepository<AssetAllocationHistory, Long> {

    List<AssetAllocationHistory> findByAssetBookIdOrderByFromDateDescIdDesc(Long assetBookId);

    List<AssetAllocationHistory> findByBuId(Long buId);
}
