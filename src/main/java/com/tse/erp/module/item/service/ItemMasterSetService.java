package com.tse.erp.module.item.service;

import com.tse.erp.module.item.dto.ItemMasterSetDto;

import java.util.List;

public interface ItemMasterSetService {

    List<ItemMasterSetDto> getAllItemMasterSets(Long buId, Long itemMasterId);

    ItemMasterSetDto getItemMasterSetById(Long id);

    ItemMasterSetDto createItemMasterSet(ItemMasterSetDto request);

    ItemMasterSetDto updateItemMasterSet(Long id, ItemMasterSetDto request);

    void deleteItemMasterSet(Long id);
}
