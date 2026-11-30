package com.tse.erp.module.asset.repository;

import com.tse.erp.module.asset.entity.AssetBookItemSpec;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AssetBookItemSpecRepository extends JpaRepository<AssetBookItemSpec, Long> {

    List<AssetBookItemSpec> findByAssetBookIdOrderBySlNoAscIdAsc(Long assetBookId);

    @Modifying
    @Query("DELETE FROM AssetBookItemSpec a WHERE a.assetBookId = :assetBookId")
    void deleteByAssetBookId(@Param("assetBookId") Long assetBookId);
}
