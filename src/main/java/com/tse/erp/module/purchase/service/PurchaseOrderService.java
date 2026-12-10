package com.tse.erp.module.purchase.service;

import com.tse.erp.module.purchase.dto.PurchaseOrderDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseOrderRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseOrderResponseDto;
import com.tse.erp.module.purchase.dto.PurchaseOrderTermsCondMapDto;

import java.util.List;

public interface PurchaseOrderService {

    List<PurchaseOrderResponseDto> getAllPurchaseOrders(
            Long bgId,
            Long buId,
            String poNo,
            Long itemStoreId,
            Long supplierId,
            String referenceType,
            Integer status);

    PurchaseOrderResponseDto getPurchaseOrderById(Long id);

    String generateNextPoNo(Long buId);

    PurchaseOrderResponseDto createPurchaseOrder(PurchaseOrderRequestDto request);

    PurchaseOrderResponseDto updatePurchaseOrder(Long id, PurchaseOrderRequestDto request);

    void deletePurchaseOrder(Long id);

    PurchaseOrderResponseDto approvePurchaseOrder(Long id);

    PurchaseOrderResponseDto addPurchaseOrderItem(Long purchaseOrderId, PurchaseOrderDtlsDto itemDto);

    PurchaseOrderResponseDto updatePurchaseOrderItem(Long purchaseOrderId, Long dtlsId, PurchaseOrderDtlsDto itemDto);

    PurchaseOrderResponseDto deletePurchaseOrderItem(Long purchaseOrderId, Long dtlsId);

    PurchaseOrderResponseDto addPurchaseOrderTerms(Long purchaseOrderId, List<PurchaseOrderTermsCondMapDto> termsList);

    PurchaseOrderResponseDto updatePurchaseOrderTerm(Long purchaseOrderId, Long termId, PurchaseOrderTermsCondMapDto termDto);

    PurchaseOrderResponseDto deletePurchaseOrderTerm(Long purchaseOrderId, Long termId);

    PurchaseOrderResponseDto reorderPurchaseOrderTerms(Long purchaseOrderId, List<Long> orderedTermIds);
}
