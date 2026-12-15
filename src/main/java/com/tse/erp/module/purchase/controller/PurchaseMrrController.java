package com.tse.erp.module.purchase.controller;

import com.tse.erp.module.purchase.dto.PurchaseMrrDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseMrrRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseMrrResponseDto;
import com.tse.erp.module.purchase.service.PurchaseMrrService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({
    "/api/v1/purchase-mrrs",
    "/api/v1/purchase-mrr",
    "/api/v1/purchase-material-rcvs",
    "/api/v1/purchase-material-rcv",
    "/api/v1/material-received"
})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PurchaseMrrController {

    private final PurchaseMrrService purchaseMrrService;

    @GetMapping
    public ResponseEntity<List<PurchaseMrrResponseDto>> getAllPurchaseMrrs(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String mrNo,
            @RequestParam(required = false) Long mrBy,
            @RequestParam(required = false) Long itemStoreId,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) String referenceType,
            @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(
                purchaseMrrService.getAllPurchaseMrrs(
                        bgId, buId, mrNo, mrBy, itemStoreId, supplierId, referenceType, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PurchaseMrrResponseDto> getPurchaseMrrById(@PathVariable Long id) {
        return ResponseEntity.ok(purchaseMrrService.getPurchaseMrrById(id));
    }

    @GetMapping("/next-code")
    public ResponseEntity<Map<String, String>> getNextMrNo(@RequestParam Long buId) {
        String mrNo = purchaseMrrService.generateNextMrNo(buId);
        return ResponseEntity.ok(Collections.singletonMap("mrNo", mrNo));
    }

    @PostMapping
    public ResponseEntity<PurchaseMrrResponseDto> createPurchaseMrr(
            @RequestBody PurchaseMrrRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(purchaseMrrService.createPurchaseMrr(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PurchaseMrrResponseDto> updatePurchaseMrr(
            @PathVariable Long id,
            @RequestBody PurchaseMrrRequestDto request) {
        return ResponseEntity.ok(purchaseMrrService.updatePurchaseMrr(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePurchaseMrr(@PathVariable Long id) {
        purchaseMrrService.deletePurchaseMrr(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/items/{dtlsId}")
    public ResponseEntity<PurchaseMrrResponseDto> updatePurchaseMrrItem(
            @PathVariable Long id,
            @PathVariable Long dtlsId,
            @RequestBody PurchaseMrrDtlsDto itemDto) {
        return ResponseEntity.ok(purchaseMrrService.updatePurchaseMrrItem(id, dtlsId, itemDto));
    }

    @DeleteMapping("/{id}/items/{dtlsId}")
    public ResponseEntity<PurchaseMrrResponseDto> deletePurchaseMrrItem(
            @PathVariable Long id,
            @PathVariable Long dtlsId) {
        return ResponseEntity.ok(purchaseMrrService.deletePurchaseMrrItem(id, dtlsId));
    }
}
