package com.tse.erp.module.item.service;

import com.tse.erp.module.item.entity.ItemUom;

import java.util.List;

public interface ItemUomService {

    List<ItemUom> getAllItemUoms(Long buId);

    ItemUom getItemUomById(Long id);

    ItemUom createItemUom(ItemUom itemUom);

    ItemUom updateItemUom(Long id, ItemUom itemUom);

    void deleteItemUom(Long id);
}
