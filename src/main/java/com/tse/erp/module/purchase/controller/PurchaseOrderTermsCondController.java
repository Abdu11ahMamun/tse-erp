package com.tse.erp.module.purchase.controller;

import com.tse.erp.module.purchase.dto.PurchaseOrderTermsCondRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseOrderTermsCondResponseDto;
import com.tse.erp.module.purchase.service.PurchaseOrderTermsCondService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/purchase-order-terms-cond", "/api/v1/po-terms-cond"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PurchaseOrderTermsCondController {

    private final PurchaseOrderTermsCondService service;

    @GetMapping
    public ResponseEntity<List<PurchaseOrderTermsCondResponseDto>> getAllTermsCond(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String termCondition,
            @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(
                service.getAllTermsCond(bgId, buId, code, termCondition, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PurchaseOrderTermsCondResponseDto> getTermsCondById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getTermsCondById(id));
    }

    @GetMapping("/next-code")
    public ResponseEntity<Map<String, Object>> getNextSortOrder(@RequestParam Long buId) {
        Integer nextSortOrder = service.getNextSortOrder(buId);
        String nextCode = service.generateNextCode(buId);
        Map<String, Object> result = new HashMap<>();
        result.put("nextSortOrder", nextSortOrder);
        result.put("nextCode", nextCode);
        return ResponseEntity.ok(result);
    }

    @PostMapping
    public ResponseEntity<PurchaseOrderTermsCondResponseDto> createTermsCond(
            @RequestBody PurchaseOrderTermsCondRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.createTermsCond(request));
    }

    @PostMapping("/bulk")
    public ResponseEntity<List<PurchaseOrderTermsCondResponseDto>> createTermsCondBulk(
            @RequestBody List<PurchaseOrderTermsCondRequestDto> requests) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.createTermsCondBulk(requests));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PurchaseOrderTermsCondResponseDto> updateTermsCond(
            @PathVariable Long id,
            @RequestBody PurchaseOrderTermsCondRequestDto request) {
        return ResponseEntity.ok(service.updateTermsCond(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTermsCond(@PathVariable Long id) {
        service.deleteTermsCond(id);
        return ResponseEntity.noContent().build();
    }
}
