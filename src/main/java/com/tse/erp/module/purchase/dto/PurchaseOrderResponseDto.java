package com.tse.erp.module.purchase.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrderResponseDto {

    private Long id;
    private Long bgId;
    private String groupName;
    private Long buId;
    private String businessUnitName;

    private LocalDate poDate;
    private String poNo;
    private Long itemStoreId;
    private String itemStoreName;
    private String referenceType;
    private String purchaseReqId;
    private String purchaseReqNo;
    private Long supplierId;
    private String supplierName;
    private String supplierAddress;
    private String subject;
    private LocalDate deliveryDate;
    private String purchaseType;
    private String modeOfPayment;
    private String currency;
    private BigDecimal rate;
    private BigDecimal ttlAmountBeforeDiscount;
    private BigDecimal discountPer;
    private BigDecimal discountAmount;
    private BigDecimal vatPer;
    private BigDecimal vatAmount;
    private BigDecimal deliveryCharge;
    private BigDecimal othersAmount;
    private BigDecimal netAmount;
    private String remarks;
    private String poApprovalStatus;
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

    private List<PurchaseOrderDtlsDto> items;
    private List<PurchaseOrderTermsCondMapDto> termsConditions;
}
