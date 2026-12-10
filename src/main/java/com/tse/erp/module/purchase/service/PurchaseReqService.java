package com.tse.erp.module.purchase.service;

import com.tse.erp.module.purchase.dto.PurchaseReqDtlsDto;
import com.tse.erp.module.purchase.dto.PurchaseReqRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseReqResponseDto;

import java.util.List;

public interface PurchaseReqService {

    List<PurchaseReqResponseDto> getAllPurchaseReqs(
            Long bgId, Long buId, String prNo, Long prBy, Long itemStoreId, Integer status);

    PurchaseReqResponseDto getPurchaseReqById(Long id);

    String generateNextPrNo(Long buId);

    PurchaseReqResponseDto createPurchaseReq(PurchaseReqRequestDto request);

    PurchaseReqResponseDto updatePurchaseReq(Long id, PurchaseReqRequestDto request);

    void deletePurchaseReq(Long id);

    PurchaseReqResponseDto approvePurchaseReq(Long id);

    PurchaseReqResponseDto addPurchaseReqItem(Long purchaseReqId, PurchaseReqDtlsDto itemDto);

    PurchaseReqResponseDto updatePurchaseReqItem(Long purchaseReqId, Long dtlsId, PurchaseReqDtlsDto itemDto);

    PurchaseReqResponseDto deletePurchaseReqItem(Long purchaseReqId, Long dtlsId);
}
