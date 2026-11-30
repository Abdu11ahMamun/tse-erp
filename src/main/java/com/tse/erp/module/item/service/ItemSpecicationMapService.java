package com.tse.erp.module.item.service;

import com.tse.erp.module.item.dto.ItemSpecicationMapDto;

import java.util.List;

public interface ItemSpecicationMapService {

    List<ItemSpecicationMapDto> getAllSpecificationMaps(Long buId, Long itemMasterId);

    ItemSpecicationMapDto getSpecificationMapById(Long id);

    ItemSpecicationMapDto createSpecificationMap(ItemSpecicationMapDto request);

    ItemSpecicationMapDto updateSpecificationMap(Long id, ItemSpecicationMapDto request);

    void deleteSpecificationMap(Long id);
}
