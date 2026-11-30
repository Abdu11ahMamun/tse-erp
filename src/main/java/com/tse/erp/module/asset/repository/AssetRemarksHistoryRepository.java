package com.tse.erp.module.asset.repository;

import com.tse.erp.module.asset.entity.AssetRemarksHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssetRemarksHistoryRepository extends JpaRepository<AssetRemarksHistory, Long> {

    List<AssetRemarksHistory> findByAssetBookIdOrderByRemarksDateDescIdDesc(Long assetBookId);

    List<AssetRemarksHistory> findByBuId(Long buId);
}
