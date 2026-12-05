package com.tse.erp.module.item.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemMasterAttributeRateDto {

    private Long id;
    private Long bgId;
    private Long buId;
    private Long itemId;
    private Long attributeId;
    private String attributeName;
    private String attributeCode;
    private BigDecimal price;
    private BigDecimal openingStock;
    private LocalDate openingDate;
    private Integer status;

    private Long createdUserId;
    private String createdUserName;
    private Long createdEmpId;
    private String createdEmpName;
    private LocalDateTime createdDatetime;
    private String createdApp;
}
