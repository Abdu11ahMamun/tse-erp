package com.tse.erp.module.item.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemSpecificationRequestDto {

    private Long bgId;
    private Long buId;
    private String specName;
    private BigDecimal sortOrder;
    private Integer status;
}
