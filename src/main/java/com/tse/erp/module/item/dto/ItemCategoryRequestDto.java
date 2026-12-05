package com.tse.erp.module.item.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemCategoryRequestDto {

    private Long bgId;
    private Long buId;
    private String categoryName;
    private String categoryCode;
    private Integer status;
}
