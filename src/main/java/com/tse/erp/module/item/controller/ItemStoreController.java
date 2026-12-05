package com.tse.erp.module.item.controller;

import com.tse.erp.module.item.dto.ItemStoreRequestDto;
import com.tse.erp.module.item.dto.ItemStoreResponseDto;
import com.tse.erp.module.item.service.ItemStoreService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/item-stores", "/api/v1/item-store"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ItemStoreController {

    private final ItemStoreService itemStoreService;

    @GetMapping
    public ResponseEntity<List<ItemStoreResponseDto>> getAllItemStores(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String storeName,
            @RequestParam(required = false) String storeCode,
            @RequestParam(required = false) Integer isDefault,
            @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(itemStoreService.getAllItemStores(bgId, buId, storeName, storeCode, isDefault, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemStoreResponseDto> getItemStoreById(@PathVariable Long id) {
        return ResponseEntity.ok(itemStoreService.getItemStoreById(id));
    }

    @GetMapping("/next-code")
    public ResponseEntity<Map<String, String>> getNextStoreCode(@RequestParam Long buId) {
        String code = itemStoreService.generateNextStoreCode(buId);
        return ResponseEntity.ok(Collections.singletonMap("storeCode", code));
    }

    @PostMapping
    public ResponseEntity<ItemStoreResponseDto> createItemStore(
            @RequestBody ItemStoreRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(itemStoreService.createItemStore(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ItemStoreResponseDto> updateItemStore(
            @PathVariable Long id,
            @RequestBody ItemStoreRequestDto request) {
        return ResponseEntity.ok(itemStoreService.updateItemStore(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteItemStore(@PathVariable Long id) {
        itemStoreService.deleteItemStore(id);
        return ResponseEntity.noContent().build();
    }
}
