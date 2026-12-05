package com.tse.erp.module.item.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemStoreRequestDto {

    private Long bgId;
    private Long buId;
    private String storeName;
    private String storeCode;
    private Integer isDefault;
    private Integer status;
    private List<Long> employeeIds;
    private String employeeId;
}
