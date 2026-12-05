package com.tse.erp.module.asset.service;

import com.tse.erp.module.asset.dto.AssetMovementDto;

import java.util.List;

public interface AssetMovementService {

    List<AssetMovementDto> getAllAssetMovements(Long buId);

    AssetMovementDto getAssetMovementById(Long id);

    AssetMovementDto createAssetMovement(AssetMovementDto dto);

    AssetMovementDto updateAssetMovement(Long id, AssetMovementDto dto);

    AssetMovementDto changeStatus(Long id, Integer status);

    AssetMovementDto approveAssetMovement(Long id);

    void deleteAssetMovement(Long id);
}
