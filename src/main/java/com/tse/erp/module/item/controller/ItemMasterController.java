package com.tse.erp.module.item.controller;

import com.tse.erp.module.item.dto.ItemMasterRequestDto;
import com.tse.erp.module.item.dto.ItemMasterResponseDto;
import com.tse.erp.module.item.service.ItemMasterService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/item-masters", "/api/v1/item-master"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ItemMasterController {

    private final ItemMasterService itemMasterService;

    @GetMapping
    public ResponseEntity<List<ItemMasterResponseDto>> getAllItemMasters(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String itemName,
            @RequestParam(required = false) Integer isAssetItem,
            @RequestParam(required = false) Integer isSalesItem,
            @RequestParam(required = false) Integer isImportItem,
            @RequestParam(required = false) Integer isSetItem,
            @RequestParam(required = false) Long itemStoreId,
            @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(itemMasterService.getAllItemMasters(
                bgId, buId, itemName, isAssetItem, isSalesItem, isImportItem, isSetItem, itemStoreId, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemMasterResponseDto> getItemMasterById(@PathVariable Long id) {
        return ResponseEntity.ok(itemMasterService.getItemMasterById(id));
    }

    @PostMapping
    public ResponseEntity<ItemMasterResponseDto> createItemMaster(
            @RequestBody ItemMasterRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(itemMasterService.createItemMaster(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ItemMasterResponseDto> updateItemMaster(
            @PathVariable Long id,
            @RequestBody ItemMasterRequestDto request) {
        return ResponseEntity.ok(itemMasterService.updateItemMaster(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteItemMaster(@PathVariable Long id) {
        itemMasterService.deleteItemMaster(id);
        return ResponseEntity.noContent().build();
    }
}
