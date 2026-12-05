package com.tse.erp.module.item.controller;

import com.tse.erp.module.item.dto.ItemSpecificationRequestDto;
import com.tse.erp.module.item.dto.ItemSpecificationResponseDto;
import com.tse.erp.module.item.service.ItemSpecificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/item-specifications", "/api/v1/item-specification"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ItemSpecificationController {

    private final ItemSpecificationService itemSpecificationService;

    @GetMapping
    public ResponseEntity<List<ItemSpecificationResponseDto>> getAllItemSpecifications(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String specName,
            @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(itemSpecificationService.getAllItemSpecifications(bgId, buId, specName, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemSpecificationResponseDto> getItemSpecificationById(@PathVariable Long id) {
        return ResponseEntity.ok(itemSpecificationService.getItemSpecificationById(id));
    }

    @GetMapping("/next-code")
    public ResponseEntity<Map<String, Object>> getNextSortOrder(@RequestParam Long buId) {
        java.math.BigDecimal nextSortOrder = itemSpecificationService.getNextSortOrder(buId);
        Map<String, Object> response = new java.util.HashMap<>();
        response.put("nextSortOrder", nextSortOrder);
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<ItemSpecificationResponseDto> createItemSpecification(
            @RequestBody ItemSpecificationRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(itemSpecificationService.createItemSpecification(request));
    }

    @PostMapping("/bulk")
    public ResponseEntity<List<ItemSpecificationResponseDto>> createItemSpecificationsBulk(
            @RequestBody List<ItemSpecificationRequestDto> requests) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(itemSpecificationService.createItemSpecificationsBulk(requests));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ItemSpecificationResponseDto> updateItemSpecification(
            @PathVariable Long id,
            @RequestBody ItemSpecificationRequestDto request) {
        return ResponseEntity.ok(itemSpecificationService.updateItemSpecification(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteItemSpecification(@PathVariable Long id) {
        itemSpecificationService.deleteItemSpecification(id);
        return ResponseEntity.noContent().build();
    }
}
