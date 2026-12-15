package com.tse.erp.module.purchase.service;

import com.tse.erp.module.purchase.dto.PurchaseMrrDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseMrrRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseMrrResponseDto;

import java.util.List;

public interface PurchaseMrrService {

    List<PurchaseMrrResponseDto> getAllPurchaseMrrs(
            Long bgId,
            Long buId,
            String mrNo,
            Long mrBy,
            Long itemStoreId,
            Long supplierId,
            String referenceType,
            Integer status);

    PurchaseMrrResponseDto getPurchaseMrrById(Long id);

    String generateNextMrNo(Long buId);

    PurchaseMrrResponseDto createPurchaseMrr(PurchaseMrrRequestDto request);

    PurchaseMrrResponseDto updatePurchaseMrr(Long id, PurchaseMrrRequestDto request);

    void deletePurchaseMrr(Long id);

    PurchaseMrrResponseDto updatePurchaseMrrItem(
            Long purchaseMrrId, Long dtlsId, PurchaseMrrDtlsDto itemDto);

    PurchaseMrrResponseDto deletePurchaseMrrItem(Long purchaseMrrId, Long dtlsId);
}
