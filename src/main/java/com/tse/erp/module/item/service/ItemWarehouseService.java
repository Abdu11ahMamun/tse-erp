package com.tse.erp.module.item.service;

import com.tse.erp.module.item.dto.ItemWarehouseRequestDto;
import com.tse.erp.module.item.dto.ItemWarehouseResponseDto;

import java.util.List;

public interface ItemWarehouseService {

    List<ItemWarehouseResponseDto> getAllItemWarehouses(
            Long bgId, Long buId, String warehouseName, String warehouseCode, String storeId, Integer isDefault, Integer status);

    ItemWarehouseResponseDto getItemWarehouseById(Long id);

    String generateNextWarehouseCode(Long buId);

    ItemWarehouseResponseDto createItemWarehouse(ItemWarehouseRequestDto request);

    ItemWarehouseResponseDto updateItemWarehouse(Long id, ItemWarehouseRequestDto request);

    void deleteItemWarehouse(Long id);
}
