package com.tse.erp.module.purchase.service;

import com.tse.erp.module.purchase.dto.PurchaseMaterialRcvDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseMaterialRcvRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseMaterialRcvResponseDto;

import java.util.List;

public interface PurchaseMaterialRcvService {

    List<PurchaseMaterialRcvResponseDto> getAllPurchaseMaterialRcvs(
            Long bgId,
            Long buId,
            String mrNo,
            Long mrBy,
            Long itemStoreId,
            Long supplierId,
            String referenceType,
            Integer status);

    PurchaseMaterialRcvResponseDto getPurchaseMaterialRcvById(Long id);

    String generateNextMrNo(Long buId);

    PurchaseMaterialRcvResponseDto createPurchaseMaterialRcv(PurchaseMaterialRcvRequestDto request);

    PurchaseMaterialRcvResponseDto updatePurchaseMaterialRcv(Long id, PurchaseMaterialRcvRequestDto request);

    void deletePurchaseMaterialRcv(Long id);

    PurchaseMaterialRcvResponseDto updatePurchaseMaterialRcvItem(
            Long purchaseMaterialRcvId, Long dtlsId, PurchaseMaterialRcvDtlsDto itemDto);

    PurchaseMaterialRcvResponseDto deletePurchaseMaterialRcvItem(Long purchaseMaterialRcvId, Long dtlsId);
}
