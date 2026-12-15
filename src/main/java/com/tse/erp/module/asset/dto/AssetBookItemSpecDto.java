package com.tse.erp.module.asset.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetBookItemSpecDto {

    private Long id;
    private Long assetBookId;
    private Integer slNo;
    private Long assetItemId;
    private String assetItemName;
    private Long itemSpecId;
    private String itemSpecName;
    private String itemSpecValue;
    private Integer isRequired;
    private String isWarGuarApplicable;
    private String warGuarDetails;
    private Integer warGuarNoOfDays;
}
