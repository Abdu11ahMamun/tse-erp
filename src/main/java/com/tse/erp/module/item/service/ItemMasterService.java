package com.tse.erp.module.item.service;

import com.tse.erp.module.item.dto.ItemMasterRequestDto;
import com.tse.erp.module.item.dto.ItemMasterResponseDto;

import java.util.List;

public interface ItemMasterService {

    List<ItemMasterResponseDto> getAllItemMasters(
            Long bgId,
            Long buId,
            String itemName,
            Integer isAssetItem,
            Integer isSalesItem,
            Integer isImportItem,
            Integer isSetItem,
            Long itemStoreId,
            Integer status);

    ItemMasterResponseDto getItemMasterById(Long id);

    ItemMasterResponseDto createItemMaster(ItemMasterRequestDto request);

    ItemMasterResponseDto updateItemMaster(Long id, ItemMasterRequestDto request);

    void deleteItemMaster(Long id);
}
