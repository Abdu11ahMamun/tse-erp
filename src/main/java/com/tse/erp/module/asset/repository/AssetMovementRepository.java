package com.tse.erp.module.asset.repository;

import com.tse.erp.module.asset.entity.AssetMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssetMovementRepository extends JpaRepository<AssetMovement, Long> {

    List<AssetMovement> findAllByOrderByIdDesc();

    List<AssetMovement> findByBuIdOrderByIdDesc(Long buId);

    List<AssetMovement> findByAssetBookIdOrderByIdDesc(Long assetBookId);
}
