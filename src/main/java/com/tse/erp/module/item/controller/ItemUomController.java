package com.tse.erp.module.item.controller;

import com.tse.erp.module.item.entity.ItemUom;
import com.tse.erp.module.item.service.ItemUomService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/item-uoms", "/api/v1/item-uom"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ItemUomController {

    private final ItemUomService itemUomService;

    @GetMapping
    public ResponseEntity<List<ItemUom>> getAllItemUoms(
            @RequestParam(required = false) Long buId) {
        return ResponseEntity.ok(itemUomService.getAllItemUoms(buId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemUom> getItemUomById(@PathVariable Long id) {
        return ResponseEntity.ok(itemUomService.getItemUomById(id));
    }

    @PostMapping
    public ResponseEntity<ItemUom> createItemUom(@RequestBody ItemUom itemUom) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(itemUomService.createItemUom(itemUom));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ItemUom> updateItemUom(
            @PathVariable Long id,
            @RequestBody ItemUom itemUom) {
        return ResponseEntity.ok(itemUomService.updateItemUom(id, itemUom));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteItemUom(@PathVariable Long id) {
        itemUomService.deleteItemUom(id);
        return ResponseEntity.noContent().build();
    }
}
