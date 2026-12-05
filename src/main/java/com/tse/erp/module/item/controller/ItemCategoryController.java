package com.tse.erp.module.item.controller;

import com.tse.erp.module.item.dto.ItemCategoryRequestDto;
import com.tse.erp.module.item.dto.ItemCategoryResponseDto;
import com.tse.erp.module.item.service.ItemCategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/item-categories", "/api/v1/item-category"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ItemCategoryController {

    private final ItemCategoryService itemCategoryService;

    @GetMapping
    public ResponseEntity<List<ItemCategoryResponseDto>> getAllItemCategories(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String categoryName,
            @RequestParam(required = false) String categoryCode,
            @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(itemCategoryService.getAllItemCategories(bgId, buId, categoryName, categoryCode, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemCategoryResponseDto> getItemCategoryById(@PathVariable Long id) {
        return ResponseEntity.ok(itemCategoryService.getItemCategoryById(id));
    }

    @GetMapping("/next-code")
    public ResponseEntity<Map<String, String>> getNextCategoryCode(@RequestParam Long buId) {
        String code = itemCategoryService.generateNextCategoryCode(buId);
        return ResponseEntity.ok(Collections.singletonMap("categoryCode", code));
    }

    @PostMapping
    public ResponseEntity<ItemCategoryResponseDto> createItemCategory(
            @RequestBody ItemCategoryRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(itemCategoryService.createItemCategory(request));
    }

    @PostMapping("/bulk")
    public ResponseEntity<List<ItemCategoryResponseDto>> createItemCategoriesBulk(
            @RequestBody List<ItemCategoryRequestDto> requests) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(itemCategoryService.createItemCategoriesBulk(requests));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ItemCategoryResponseDto> updateItemCategory(
            @PathVariable Long id,
            @RequestBody ItemCategoryRequestDto request) {
        return ResponseEntity.ok(itemCategoryService.updateItemCategory(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteItemCategory(@PathVariable Long id) {
        itemCategoryService.deleteItemCategory(id);
        return ResponseEntity.noContent().build();
    }
}
