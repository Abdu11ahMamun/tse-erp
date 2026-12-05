package com.tse.erp.module.item.service;

import com.tse.erp.module.item.dto.ItemSpecificationRequestDto;
import com.tse.erp.module.item.dto.ItemSpecificationResponseDto;

import java.util.List;

public interface ItemSpecificationService {

    List<ItemSpecificationResponseDto> getAllItemSpecifications(
            Long bgId, Long buId, String specName, Integer status);

    ItemSpecificationResponseDto getItemSpecificationById(Long id);

    java.math.BigDecimal getNextSortOrder(Long buId);

    ItemSpecificationResponseDto createItemSpecification(ItemSpecificationRequestDto request);

    List<ItemSpecificationResponseDto> createItemSpecificationsBulk(List<ItemSpecificationRequestDto> requests);

    ItemSpecificationResponseDto updateItemSpecification(Long id, ItemSpecificationRequestDto request);

    void deleteItemSpecification(Long id);
}
