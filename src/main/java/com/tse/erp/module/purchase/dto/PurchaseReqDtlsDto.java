package com.tse.erp.module.purchase.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseReqDtlsDto {

    private Long id;
    private Long purchaseReqId;
    private Long itemId;
    private String itemName;
    private String itemSpecification;
    private Long itemUomId;
    private String itemUomName;
    private BigDecimal qty;
    private BigDecimal orderedQty;
    private BigDecimal remainingQty;
    private LocalDate requiredDate;
    private String priority;
    private Integer status;
    private List<PurchaseReqSpecDtlsDto> specDtls;
}
