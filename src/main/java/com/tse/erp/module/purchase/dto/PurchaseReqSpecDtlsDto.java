package com.tse.erp.module.purchase.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseReqSpecDtlsDto {

    private Long id;
    private Long purchaseReqDtlsId;
    private Integer slNo;
    private Long itemId;
    private String itemName;
    private Long itemSpecId;
    private String itemSpecName;
    private String itemSpecValue;
    private Integer status;
}
