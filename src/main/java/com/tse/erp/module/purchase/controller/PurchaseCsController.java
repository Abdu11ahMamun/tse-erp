package com.tse.erp.module.purchase.controller;

import com.tse.erp.module.purchase.dto.PurchaseCsItemDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseCsItemSuppMapDto;
import com.tse.erp.module.purchase.dto.PurchaseCsRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseCsResponseDto;
import com.tse.erp.module.purchase.service.PurchaseCsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/purchase-cs")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PurchaseCsController {

    private final PurchaseCsService purchaseCsService;

    @GetMapping
    public ResponseEntity<List<PurchaseCsResponseDto>> getAllPurchaseCs(
            @RequestParam(required = false) Long bgId,
            @RequestParam(required = false) Long buId,
            @RequestParam(required = false) String csNo,
            @RequestParam(required = false) Long itemStoreId,
            @RequestParam(required = false) String referenceType,
            @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(
                purchaseCsService.getAllPurchaseCs(bgId, buId, csNo, itemStoreId, referenceType, status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PurchaseCsResponseDto> getPurchaseCsById(@PathVariable Long id) {
        return ResponseEntity.ok(purchaseCsService.getPurchaseCsById(id));
    }

    @GetMapping("/next-code")
    public ResponseEntity<Map<String, String>> getNextCsNo(@RequestParam Long buId) {
        String csNo = purchaseCsService.generateNextCsNo(buId);
        return ResponseEntity.ok(Collections.singletonMap("csNo", csNo));
    }

    @PostMapping
    public ResponseEntity<PurchaseCsResponseDto> createPurchaseCs(
            @RequestBody PurchaseCsRequestDto request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(purchaseCsService.createPurchaseCs(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PurchaseCsResponseDto> updatePurchaseCs(
            @PathVariable Long id,
            @RequestBody PurchaseCsRequestDto request) {
        return ResponseEntity.ok(purchaseCsService.updatePurchaseCs(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePurchaseCs(@PathVariable Long id) {
        purchaseCsService.deletePurchaseCs(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<PurchaseCsResponseDto> approvePurchaseCs(@PathVariable Long id) {
        return ResponseEntity.ok(purchaseCsService.approvePurchaseCs(id));
    }

    @PostMapping("/{id}/items")
    public ResponseEntity<PurchaseCsResponseDto> addPurchaseCsItem(
            @PathVariable Long id,
            @RequestBody PurchaseCsItemDtlsDto itemDto) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(purchaseCsService.addPurchaseCsItem(id, itemDto));
    }

    @PutMapping("/{id}/items/{dtlsId}")
    public ResponseEntity<PurchaseCsResponseDto> updatePurchaseCsItem(
            @PathVariable Long id,
            @PathVariable Long dtlsId,
            @RequestBody PurchaseCsItemDtlsDto itemDto) {
        return ResponseEntity.ok(purchaseCsService.updatePurchaseCsItem(id, dtlsId, itemDto));
    }

    @DeleteMapping("/{id}/items/{dtlsId}")
    public ResponseEntity<PurchaseCsResponseDto> deletePurchaseCsItem(
            @PathVariable Long id,
            @PathVariable Long dtlsId) {
        return ResponseEntity.ok(purchaseCsService.deletePurchaseCsItem(id, dtlsId));
    }

    @PostMapping("/{id}/supplier-quotations")
    public ResponseEntity<PurchaseCsResponseDto> addSupplierQuotation(
            @PathVariable Long id,
            @RequestBody PurchaseCsItemSuppMapDto quotationDto) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(purchaseCsService.addSupplierQuotation(id, quotationDto));
    }

    @PutMapping("/{id}/supplier-quotations/{mapId}")
    public ResponseEntity<PurchaseCsResponseDto> updateSupplierQuotation(
            @PathVariable Long id,
            @PathVariable Long mapId,
            @RequestBody PurchaseCsItemSuppMapDto quotationDto) {
        return ResponseEntity.ok(purchaseCsService.updateSupplierQuotation(id, mapId, quotationDto));
    }

    @DeleteMapping("/{id}/supplier-quotations/{mapId}")
    public ResponseEntity<PurchaseCsResponseDto> deleteSupplierQuotation(
            @PathVariable Long id,
            @PathVariable Long mapId) {
        return ResponseEntity.ok(purchaseCsService.deleteSupplierQuotation(id, mapId));
    }

    @GetMapping("/{id}/items/{dtlsId}/supplier-quotations")
    public ResponseEntity<List<PurchaseCsItemSuppMapDto>> getSupplierQuotationsByItem(
            @PathVariable Long id,
            @PathVariable Long dtlsId) {
        return ResponseEntity.ok(purchaseCsService.getSupplierQuotationsByItem(id, dtlsId));
    }

    @PutMapping("/{id}/items/{dtlsId}/supplier-quotations")
    public ResponseEntity<PurchaseCsResponseDto> saveSupplierQuotationsForItem(
            @PathVariable Long id,
            @PathVariable Long dtlsId,
            @RequestBody List<PurchaseCsItemSuppMapDto> quotations) {
        return ResponseEntity.ok(purchaseCsService.saveSupplierQuotationsForItem(id, dtlsId, quotations));
    }
}
