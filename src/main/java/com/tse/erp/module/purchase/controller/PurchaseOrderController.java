package com.tse.erp.module.purchase.controller;

import com.tse.erp.module.purchase.dto.PurchaseOrderDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseOrderRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseOrderResponseDto;
import com.tse.erp.module.purchase.dto.PurchaseOrderTermsCondMapDto;
import com.tse.erp.module.purchase.service.PurchaseOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/v1/purchase-orders", "/api/v1/purchase-order"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    @GetMapping
    public ResponseEntity<List<PurchaseOrderResponseDto>> getAllPurchaseOrders(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String poNo,
            @RequestParam(required = false) Long itemStoreId,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) String referenceType,
            @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(
                purchaseOrderService.getAllPurchaseOrders(
                        bgId, buId, poNo, itemStoreId, supplierId, referenceType, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PurchaseOrderResponseDto> getPurchaseOrderById(@PathVariable Long id) {
        return ResponseEntity.ok(purchaseOrderService.getPurchaseOrderById(id));
    }

    @GetMapping("/next-code")
    public ResponseEntity<Map<String, String>> getNextPoNo(@RequestParam Long buId) {
        String poNo = purchaseOrderService.generateNextPoNo(buId);
        return ResponseEntity.ok(Collections.singletonMap("poNo", poNo));
    }

    @PostMapping
    public ResponseEntity<PurchaseOrderResponseDto> createPurchaseOrder(
            @RequestBody PurchaseOrderRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(purchaseOrderService.createPurchaseOrder(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PurchaseOrderResponseDto> updatePurchaseOrder(
            @PathVariable Long id,
            @RequestBody PurchaseOrderRequestDto request) {
        return ResponseEntity.ok(purchaseOrderService.updatePurchaseOrder(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePurchaseOrder(@PathVariable Long id) {
        purchaseOrderService.deletePurchaseOrder(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<PurchaseOrderResponseDto> approvePurchaseOrder(@PathVariable Long id) {
        return ResponseEntity.ok(purchaseOrderService.approvePurchaseOrder(id));
    }

    @PostMapping("/{id}/items")
    public ResponseEntity<PurchaseOrderResponseDto> addPurchaseOrderItem(
            @PathVariable Long id,
            @RequestBody PurchaseOrderDtlsDto itemDto) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(purchaseOrderService.addPurchaseOrderItem(id, itemDto));
    }

    @PutMapping("/{id}/items/{dtlsId}")
    public ResponseEntity<PurchaseOrderResponseDto> updatePurchaseOrderItem(
            @PathVariable Long id,
            @PathVariable Long dtlsId,
            @RequestBody PurchaseOrderDtlsDto itemDto) {
        return ResponseEntity.ok(purchaseOrderService.updatePurchaseOrderItem(id, dtlsId, itemDto));
    }

    @DeleteMapping("/{id}/items/{dtlsId}")
    public ResponseEntity<PurchaseOrderResponseDto> deletePurchaseOrderItem(
            @PathVariable Long id,
            @PathVariable Long dtlsId) {
        return ResponseEntity.ok(purchaseOrderService.deletePurchaseOrderItem(id, dtlsId));
    }

    @PostMapping("/{id}/terms")
    public ResponseEntity<PurchaseOrderResponseDto> addPurchaseOrderTerms(
            @PathVariable Long id,
            @RequestBody List<PurchaseOrderTermsCondMapDto> termsList) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(purchaseOrderService.addPurchaseOrderTerms(id, termsList));
    }

    @PutMapping("/{id}/terms/reorder")
    public ResponseEntity<PurchaseOrderResponseDto> reorderPurchaseOrderTerms(
            @PathVariable Long id,
            @RequestBody List<Long> orderedTermIds) {
        return ResponseEntity.ok(purchaseOrderService.reorderPurchaseOrderTerms(id, orderedTermIds));
    }

    @PutMapping("/{id}/terms/{termId}")
    public ResponseEntity<PurchaseOrderResponseDto> updatePurchaseOrderTerm(
            @PathVariable Long id,
            @PathVariable Long termId,
            @RequestBody PurchaseOrderTermsCondMapDto termDto) {
        return ResponseEntity.ok(purchaseOrderService.updatePurchaseOrderTerm(id, termId, termDto));
    }

    @DeleteMapping("/{id}/terms/{termId}")
    public ResponseEntity<PurchaseOrderResponseDto> deletePurchaseOrderTerm(
            @PathVariable Long id,
            @PathVariable Long termId) {
        return ResponseEntity.ok(purchaseOrderService.deletePurchaseOrderTerm(id, termId));
    }
}
