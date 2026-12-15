package com.tse.erp.module.purchase.service;

import com.tse.erp.module.purchase.dto.PurchaseCsItemDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseCsItemSuppMapDto;
import com.tse.erp.module.purchase.dto.PurchaseCsRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseCsResponseDto;

import java.util.List;

public interface PurchaseCsService {

    List<PurchaseCsResponseDto> getAllPurchaseCs(
            Long bgId,
            Long buId,
            String csNo,
            Long itemStoreId,
            String referenceType,
            Integer status);

    PurchaseCsResponseDto getPurchaseCsById(Long id);

    String generateNextCsNo(Long buId);

    PurchaseCsResponseDto createPurchaseCs(PurchaseCsRequestDto request);

    PurchaseCsResponseDto updatePurchaseCs(Long id, PurchaseCsRequestDto request);

    void deletePurchaseCs(Long id);

    PurchaseCsResponseDto approvePurchaseCs(Long id);

    PurchaseCsResponseDto addPurchaseCsItem(Long purchaseCsId, PurchaseCsItemDtlsDto itemDto);

    PurchaseCsResponseDto updatePurchaseCsItem(Long purchaseCsId, Long dtlsId, PurchaseCsItemDtlsDto itemDto);

    PurchaseCsResponseDto deletePurchaseCsItem(Long purchaseCsId, Long dtlsId);

    PurchaseCsResponseDto addSupplierQuotation(Long purchaseCsId, PurchaseCsItemSuppMapDto quotationDto);

    PurchaseCsResponseDto updateSupplierQuotation(
            Long purchaseCsId, Long mapId, PurchaseCsItemSuppMapDto quotationDto);

    PurchaseCsResponseDto deleteSupplierQuotation(Long purchaseCsId, Long mapId);

    List<PurchaseCsItemSuppMapDto> getSupplierQuotationsByItem(Long purchaseCsId, Long dtlsId);

    PurchaseCsResponseDto saveSupplierQuotationsForItem(
            Long purchaseCsId, Long dtlsId, List<PurchaseCsItemSuppMapDto> quotations);
}
