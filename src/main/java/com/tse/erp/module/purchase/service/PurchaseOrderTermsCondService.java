package com.tse.erp.module.purchase.service;

import com.tse.erp.module.purchase.dto.PurchaseOrderTermsCondRequestDto;
import com.tse.erp.module.purchase.dto.PurchaseOrderTermsCondResponseDto;

import java.util.List;

public interface PurchaseOrderTermsCondService {

    List<PurchaseOrderTermsCondResponseDto> getAllTermsCond(
            Long bgId,
            Long buId,
            String code,
            String termCondition,
            Integer status);

    PurchaseOrderTermsCondResponseDto getTermsCondById(Long id);

    Integer getNextSortOrder(Long buId);

    String generateNextCode(Long buId);

    PurchaseOrderTermsCondResponseDto createTermsCond(PurchaseOrderTermsCondRequestDto request);

    List<PurchaseOrderTermsCondResponseDto> createTermsCondBulk(List<PurchaseOrderTermsCondRequestDto> requests);

    PurchaseOrderTermsCondResponseDto updateTermsCond(Long id, PurchaseOrderTermsCondRequestDto request);

    void deleteTermsCond(Long id);
}
