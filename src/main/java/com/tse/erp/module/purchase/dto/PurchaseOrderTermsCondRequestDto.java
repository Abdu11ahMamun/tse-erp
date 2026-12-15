package com.tse.erp.module.purchase.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrderTermsCondRequestDto {

    private Long bgId;
    private Long buId;
    private Integer sortOrder;
    private String termConditionCode;
    private String termCondition;
    private Integer status;
}
