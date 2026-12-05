package com.tse.erp.module.item.service;

import com.tse.erp.module.item.dto.ItemAttributeRequestDto;
import com.tse.erp.module.item.dto.ItemAttributeResponseDto;

import java.util.List;

public interface ItemAttributeService {

    List<ItemAttributeResponseDto> getAllItemAttributes(Long bgId, Long buId, String attributeName, String attributeCode, Integer status);

    ItemAttributeResponseDto getItemAttributeById(Long id);

    String generateNextAttributeCode(Long buId);

    ItemAttributeResponseDto createItemAttribute(ItemAttributeRequestDto request);

    List<ItemAttributeResponseDto> createItemAttributesBulk(List<ItemAttributeRequestDto> requests);

    ItemAttributeResponseDto updateItemAttribute(Long id, ItemAttributeRequestDto request);

    void deleteItemAttribute(Long id);
}
