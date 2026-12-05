package com.tse.erp.module.item.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemAttributeRequestDto {

    private Long bgId;
    private Long buId;
    private String attributeName;
    private String attributeCode;
    private Integer status;
}
