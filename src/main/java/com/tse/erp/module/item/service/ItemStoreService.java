package com.tse.erp.module.item.service;

import com.tse.erp.module.item.dto.ItemStoreRequestDto;
import com.tse.erp.module.item.dto.ItemStoreResponseDto;

import java.util.List;

public interface ItemStoreService {

    List<ItemStoreResponseDto> getAllItemStores(
            Long bgId, Long buId, String storeName, String storeCode, Integer isDefault, Integer status);

    ItemStoreResponseDto getItemStoreById(Long id);

    String generateNextStoreCode(Long buId);

    ItemStoreResponseDto createItemStore(ItemStoreRequestDto request);

    ItemStoreResponseDto updateItemStore(Long id, ItemStoreRequestDto request);

    void deleteItemStore(Long id);
}
