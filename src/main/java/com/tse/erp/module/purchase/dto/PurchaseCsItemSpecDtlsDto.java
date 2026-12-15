package com.tse.erp.module.purchase.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseCsItemSpecDtlsDto {

    private Long id;
    private Long purchaseCsItemDtlsId;
    private Integer slNo;
    private Long itemId;
    private String itemName;
    private Long itemSpecId;
    private String itemSpecName;
    private String itemSpecValue;
    private String isWarGuarApplicable;
    private String warGuarDetails;
    private Integer warGuarNoOfDays;
    private Integer status;
}
