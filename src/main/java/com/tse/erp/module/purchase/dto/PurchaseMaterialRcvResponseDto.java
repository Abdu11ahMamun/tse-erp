package com.tse.erp.module.purchase.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseMaterialRcvResponseDto {

    private Long id;
    private Long bgId;
    private String groupName;
    private Long buId;
    private String businessUnitName;

    private LocalDate mrDate;
    private String mrNo;
    private Long mrBy;
    private String mrByName;
    private String referenceType;
    private Long purchaseOrderId;
    private String poNo;
    private Long itemStoreId;
    private String itemStoreName;
    private String rack;
    private String bin;
    private Long supplierId;
    private String supplierName;
    private String supplierAddress;
    private String challanNo;
    private LocalDate challanDate;
    private String gatePassNo;
    private LocalDate gatePassDate;
    private String remarks;
    private Integer status;

    // Audit Info
    private Long createdUserId;
    private String createdUserName;
    private Long createdEmpId;
    private String createdEmpName;
    private LocalDateTime createdDatetime;
    private String createdApp;

    private Long updatedUserId;
    private String updatedUserName;
    private Long updatedEmpId;
    private String updatedEmpName;
    private LocalDateTime updatedDatetime;
    private String updatedApp;

    private List<PurchaseMaterialRcvDtlsDto> items;
}
