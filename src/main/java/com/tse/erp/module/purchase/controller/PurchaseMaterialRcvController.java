package com.tse.erp.module.purchase.controller;

import com.tse.erp.module.purchase.dto.PurchaseMaterialRcvDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseMaterialRcvRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseMaterialRcvResponseDto;
import com.tse.erp.module.purchase.service.PurchaseMaterialRcvService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/purchase-material-rcvs", "/api/v1/purchase-material-rcv", "/api/v1/material-received"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PurchaseMaterialRcvController {

    private final PurchaseMaterialRcvService purchaseMaterialRcvService;

    @GetMapping
    public ResponseEntity<List<PurchaseMaterialRcvResponseDto>> getAllPurchaseMaterialRcvs(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String mrNo,
            @RequestParam(required = false) Long mrBy,
            @RequestParam(required = false) Long itemStoreId,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) String referenceType,
            @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(
                purchaseMaterialRcvService.getAllPurchaseMaterialRcvs(
                        bgId, buId, mrNo, mrBy, itemStoreId, supplierId, referenceType, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PurchaseMaterialRcvResponseDto> getPurchaseMaterialRcvById(@PathVariable Long id) {
        return ResponseEntity.ok(purchaseMaterialRcvService.getPurchaseMaterialRcvById(id));
    }

    @GetMapping("/next-code")
    public ResponseEntity<Map<String, String>> getNextMrNo(@RequestParam Long buId) {
        String mrNo = purchaseMaterialRcvService.generateNextMrNo(buId);
        return ResponseEntity.ok(Collections.singletonMap("mrNo", mrNo));
    }

    @PostMapping
    public ResponseEntity<PurchaseMaterialRcvResponseDto> createPurchaseMaterialRcv(
            @RequestBody PurchaseMaterialRcvRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(purchaseMaterialRcvService.createPurchaseMaterialRcv(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PurchaseMaterialRcvResponseDto> updatePurchaseMaterialRcv(
            @PathVariable Long id,
            @RequestBody PurchaseMaterialRcvRequestDto request) {
        return ResponseEntity.ok(purchaseMaterialRcvService.updatePurchaseMaterialRcv(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePurchaseMaterialRcv(@PathVariable Long id) {
        purchaseMaterialRcvService.deletePurchaseMaterialRcv(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/items/{dtlsId}")
    public ResponseEntity<PurchaseMaterialRcvResponseDto> updatePurchaseMaterialRcvItem(
            @PathVariable Long id,
            @PathVariable Long dtlsId,
            @RequestBody PurchaseMaterialRcvDtlsDto itemDto) {
        return ResponseEntity.ok(purchaseMaterialRcvService.updatePurchaseMaterialRcvItem(id, dtlsId, itemDto));
    }

    @DeleteMapping("/{id}/items/{dtlsId}")
    public ResponseEntity<PurchaseMaterialRcvResponseDto> deletePurchaseMaterialRcvItem(
            @PathVariable Long id,
            @PathVariable Long dtlsId) {
        return ResponseEntity.ok(purchaseMaterialRcvService.deletePurchaseMaterialRcvItem(id, dtlsId));
    }
}
