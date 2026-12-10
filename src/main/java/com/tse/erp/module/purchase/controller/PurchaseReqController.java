package com.tse.erp.module.purchase.controller;

import com.tse.erp.module.purchase.dto.PurchaseReqDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseReqRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseReqResponseDto;
import com.tse.erp.module.purchase.service.PurchaseReqService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/purchase-requisitions", "/api/v1/purchase-req"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PurchaseReqController {

    private final PurchaseReqService purchaseReqService;

    @GetMapping
    public ResponseEntity<List<PurchaseReqResponseDto>> getAllPurchaseReqs(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String prNo,
            @RequestParam(required = false) Long prBy,
            @RequestParam(required = false) Long itemStoreId,
            @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(
                purchaseReqService.getAllPurchaseReqs(bgId, buId, prNo, prBy, itemStoreId, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PurchaseReqResponseDto> getPurchaseReqById(@PathVariable Long id) {
        return ResponseEntity.ok(purchaseReqService.getPurchaseReqById(id));
    }

    @GetMapping("/next-code")
    public ResponseEntity<Map<String, String>> getNextPrNo(@RequestParam Long buId) {
        String prNo = purchaseReqService.generateNextPrNo(buId);
        return ResponseEntity.ok(Collections.singletonMap("prNo", prNo));
    }

    @PostMapping
    public ResponseEntity<PurchaseReqResponseDto> createPurchaseReq(
            @RequestBody PurchaseReqRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(purchaseReqService.createPurchaseReq(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PurchaseReqResponseDto> updatePurchaseReq(
            @PathVariable Long id,
            @RequestBody PurchaseReqRequestDto request) {
        return ResponseEntity.ok(purchaseReqService.updatePurchaseReq(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePurchaseReq(@PathVariable Long id) {
        purchaseReqService.deletePurchaseReq(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<PurchaseReqResponseDto> approvePurchaseReq(@PathVariable Long id) {
        return ResponseEntity.ok(purchaseReqService.approvePurchaseReq(id));
    }

    @PostMapping("/{id}/items")
    public ResponseEntity<PurchaseReqResponseDto> addPurchaseReqItem(
            @PathVariable Long id,
            @RequestBody PurchaseReqDtlsDto itemDto) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(purchaseReqService.addPurchaseReqItem(id, itemDto));
    }

    @PutMapping("/{id}/items/{dtlsId}")
    public ResponseEntity<PurchaseReqResponseDto> updatePurchaseReqItem(
            @PathVariable Long id,
            @PathVariable Long dtlsId,
            @RequestBody PurchaseReqDtlsDto itemDto) {
        return ResponseEntity.ok(purchaseReqService.updatePurchaseReqItem(id, dtlsId, itemDto));
    }

    @DeleteMapping("/{id}/items/{dtlsId}")
    public ResponseEntity<PurchaseReqResponseDto> deletePurchaseReqItem(
            @PathVariable Long id,
            @PathVariable Long dtlsId) {
        return ResponseEntity.ok(purchaseReqService.deletePurchaseReqItem(id, dtlsId));
    }
}
