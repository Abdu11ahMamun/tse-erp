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
public class PurchaseCsRequestDto {

    private Long bgId;
    private Long buId;
    private LocalDate csDate;
    private String csNo;
    private Long itemStoreId;
    private String referenceType;
    private String purchaseReqId;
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
    private String csApprovalStatus;
    private Integer status;
    private List<PurchaseCsItemDtlsDto> items;
    private List<PurchaseCsItemSuppMapDto> supplierQuotations;
}
