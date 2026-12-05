package com.tse.erp.module.item.service;

import com.tse.erp.module.item.dto.ItemBrandRequestDto;
import com.tse.erp.module.item.dto.ItemBrandResponseDto;

import java.util.List;

public interface ItemBrandService {

    List<ItemBrandResponseDto> getAllItemBrands(Long bgId, Long buId, String brandName, String brandCode, Integer status);

    ItemBrandResponseDto getItemBrandById(Long id);

    String generateNextBrandCode(Long buId);

    ItemBrandResponseDto createItemBrand(ItemBrandRequestDto request);

    ItemBrandResponseDto updateItemBrand(Long id, ItemBrandRequestDto request);

    void deleteItemBrand(Long id);
}
