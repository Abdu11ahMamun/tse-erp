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
public class AssetRegisterNumberDto {

    private Long id;
    private Long assetBookId;
    private Long assetItemId;
    private String assetItemName;
    private Integer slNo;
    private String assetNumber;
    private String numberType;
}
