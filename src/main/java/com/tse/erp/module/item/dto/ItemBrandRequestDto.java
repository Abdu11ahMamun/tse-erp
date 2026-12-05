package com.tse.erp.module.item.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemBrandRequestDto {

    private Long bgId;
    private Long buId;
    private String brandName;
    private String brandCode;
    private Integer status;
}
