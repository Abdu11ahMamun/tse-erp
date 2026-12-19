package com.tse.erp.module.hr.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmploymentTypeRequestDto {

    private Long bgId;
    private Long buId;
    private String category;
    private String typeName;
    private String shortName;
    private BigDecimal sortOrder;
    private Boolean isDateFieldRequired;
    private String dateFieldLabel;
    private Integer status;
}
