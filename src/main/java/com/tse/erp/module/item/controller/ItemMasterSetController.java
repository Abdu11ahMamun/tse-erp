package com.tse.erp.module.item.controller;

import com.tse.erp.module.item.dto.ItemMasterSetDto;
import com.tse.erp.module.item.service.ItemMasterSetService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/item-master-sets")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ItemMasterSetController {

    private final ItemMasterSetService itemMasterSetService;

    @GetMapping
    public ResponseEntity<List<ItemMasterSetDto>> getAll(
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) Long itemMasterId) {
        return ResponseEntity.ok(itemMasterSetService.getAllItemMasterSets(buId, itemMasterId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemMasterSetDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(itemMasterSetService.getItemMasterSetById(id));
    }

    @PostMapping
    public ResponseEntity<ItemMasterSetDto> create(@RequestBody ItemMasterSetDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(itemMasterSetService.createItemMasterSet(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ItemMasterSetDto> update(
            @PathVariable Long id,
            @RequestBody ItemMasterSetDto request) {
        return ResponseEntity.ok(itemMasterSetService.updateItemMasterSet(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        itemMasterSetService.deleteItemMasterSet(id);
        return ResponseEntity.noContent().build();
    }
}
