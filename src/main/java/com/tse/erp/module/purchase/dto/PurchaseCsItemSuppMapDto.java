package com.tse.erp.module.purchase.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseCsItemSuppMapDto {

    private Long id;
    private Long bgId;
    private Long buId;
    private LocalDate csDate;
    private String csNo;
    private Long purchaseCsId;
    private Long purchaseCsItemDtlsId;
    private String referenceType;
    private String purchaseReqId;
    private String purchaseReqNo;
    private Long itemId;
    private String itemName;
    private Long supplierId;
    private String supplierName;
    private String supplierAddress;
    private String purchaseType;
    private String modeOfPayment;
    private String currency;
    private BigDecimal rate;
    private BigDecimal unitPrice;
    private BigDecimal ttlAmountBeforeDiscount;
    private BigDecimal discountPer;
    private BigDecimal discountAmount;
    private BigDecimal vatPer;
    private BigDecimal vatAmount;
    private BigDecimal deliveryCharge;
    private BigDecimal othersAmount;
    private BigDecimal netAmount;
    private String remarks;
    private Integer status;
}
