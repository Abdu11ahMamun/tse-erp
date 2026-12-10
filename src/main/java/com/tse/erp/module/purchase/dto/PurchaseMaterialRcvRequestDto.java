package com.tse.erp.module.purchase.dto;

import lombok.*;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseMaterialRcvRequestDto {

    private Long bgId;
    private Long buId;
    private LocalDate mrDate;
    private String mrNo;
    private Long mrBy;
    private String referenceType;
    private Long purchaseOrderId;
    private String poNo;
    private Long itemStoreId;
    private String rack;
    private String bin;
    private Long supplierId;
    private String supplierAddress;
    private String challanNo;
    private LocalDate challanDate;
    private String gatePassNo;
    private LocalDate gatePassDate;
    private String remarks;
    private Integer status;
    private List<PurchaseMaterialRcvDtlsDto> items;
}
