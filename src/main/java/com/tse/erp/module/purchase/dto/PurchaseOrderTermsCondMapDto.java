package com.tse.erp.module.purchase.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrderTermsCondMapDto {

    private Long id;
    private Long purchaseOrderId;
    private Integer sortOrder;
    private String termConditionCode;
    private String termCondition;
    private Integer status;
}
