package com.tse.erp.module.hr.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DepartmentRequestDto {

    private Long bgId;
    private Long buId;
    private String departmentName;
    private String shortName;
    private BigDecimal sortOrder;
    private Integer status;
}
