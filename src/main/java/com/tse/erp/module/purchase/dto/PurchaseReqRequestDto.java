package com.tse.erp.module.purchase.dto;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseReqRequestDto {

    private Long bgId;
    private Long buId;
    private LocalDate prDate;
    private LocalDate requiredDate;
    private String prNo;
    private Long prBy;
    private Long itemStoreId;
    private String remarks;
    private String prApprovalStatus;
    private Integer status;
    private java.util.List<PurchaseReqDtlsDto> items;
}
