package com.tse.erp.module.purchase.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrderRequestDto {

    private Long bgId;
    private Long buId;
    private LocalDate poDate;
    private String poNo;
    private Long itemStoreId;
    private String referenceType;
    private String purchaseReqId;
    private Long supplierId;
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
    private List<PurchaseOrderDtlsDto> items;
    private List<PurchaseOrderTermsCondMapDto> termsConditions;
}
