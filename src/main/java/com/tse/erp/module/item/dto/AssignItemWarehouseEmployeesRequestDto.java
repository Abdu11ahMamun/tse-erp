package com.tse.erp.module.item.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignItemWarehouseEmployeesRequestDto {

    private Long bgId;
    private Long buId;
    private Long warehouseId;
    private List<Long> employeeIds;
    private String employeeId;
    private Integer status;
}
