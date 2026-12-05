package com.tse.erp.module.item.service;

import com.tse.erp.module.item.dto.ItemCategoryRequestDto;
import com.tse.erp.module.item.dto.ItemCategoryResponseDto;

import java.util.List;

public interface ItemCategoryService {

    List<ItemCategoryResponseDto> getAllItemCategories(Long bgId, Long buId, String categoryName, String categoryCode, Integer status);

    ItemCategoryResponseDto getItemCategoryById(Long id);

    String generateNextCategoryCode(Long buId);

    ItemCategoryResponseDto createItemCategory(ItemCategoryRequestDto request);

    List<ItemCategoryResponseDto> createItemCategoriesBulk(List<ItemCategoryRequestDto> requests);

    ItemCategoryResponseDto updateItemCategory(Long id, ItemCategoryRequestDto request);

    void deleteItemCategory(Long id);
}
