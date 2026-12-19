package com.tse.erp.module.admin.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserEmployeeHistoryRowDto {

    private Long id;
    private Long bgId;
    private Long buId;
    private Long userId;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private Long deptId;
    private Long desigId;
    private LocalDateTime validFromDate;
    private LocalDateTime validToDate;
    private Integer status;
}
