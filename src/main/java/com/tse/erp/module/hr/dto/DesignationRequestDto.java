package com.tse.erp.module.hr.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DesignationRequestDto {

    private Long bgId;
    private Long buId;
    private String designationName;
    private String shortName;
    private BigDecimal sortOrder;
    private Integer status;
}
