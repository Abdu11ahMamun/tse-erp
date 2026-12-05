package com.tse.erp.module.item.controller;

import com.tse.erp.module.item.dto.ItemAttributeRequestDto;
import com.tse.erp.module.item.dto.ItemAttributeResponseDto;
import com.tse.erp.module.item.service.ItemAttributeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/item-attributes", "/api/v1/item-attribute"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ItemAttributeController {

    private final ItemAttributeService itemAttributeService;

    @GetMapping
    public ResponseEntity<List<ItemAttributeResponseDto>> getAllItemAttributes(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String attributeName,
            @RequestParam(required = false) String attributeCode,
            @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(itemAttributeService.getAllItemAttributes(bgId, buId, attributeName, attributeCode, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemAttributeResponseDto> getItemAttributeById(@PathVariable Long id) {
        return ResponseEntity.ok(itemAttributeService.getItemAttributeById(id));
    }

    @GetMapping("/next-code")
    public ResponseEntity<Map<String, String>> getNextAttributeCode(@RequestParam Long buId) {
        String code = itemAttributeService.generateNextAttributeCode(buId);
        return ResponseEntity.ok(Collections.singletonMap("attributeCode", code));
    }

    @PostMapping
    public ResponseEntity<ItemAttributeResponseDto> createItemAttribute(
            @RequestBody ItemAttributeRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(itemAttributeService.createItemAttribute(request));
    }

    @PostMapping("/bulk")
    public ResponseEntity<List<ItemAttributeResponseDto>> createItemAttributesBulk(
            @RequestBody List<ItemAttributeRequestDto> requests) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(itemAttributeService.createItemAttributesBulk(requests));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ItemAttributeResponseDto> updateItemAttribute(
            @PathVariable Long id,
            @RequestBody ItemAttributeRequestDto request) {
        return ResponseEntity.ok(itemAttributeService.updateItemAttribute(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteItemAttribute(@PathVariable Long id) {
        itemAttributeService.deleteItemAttribute(id);
        return ResponseEntity.noContent().build();
    }
}
