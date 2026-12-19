package com.tse.erp.module.hr.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeptDesigMapRequestDto {

    private Long bgId;
    private Long buId;
    private Long deptId;
    private Long desigId;
    private Integer status;
}
