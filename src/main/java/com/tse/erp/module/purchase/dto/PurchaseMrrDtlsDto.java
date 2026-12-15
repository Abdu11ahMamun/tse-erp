package com.tse.erp.module.purchase.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseMrrDtlsDto {

    private Long id;
    private Long purchaseMrrId;
    private Long purchaseOrderDtlsId;
    private String purchaseOrderNo;
    private Long itemId;
    private String itemName;
    private Integer isAssetItem;
    private String itemSpecification;
    private Long itemUomId;
    private String itemUomName;
    private BigDecimal qty;
    private BigDecimal balanceQty;
    private BigDecimal poQty;
    private BigDecimal availableQty;
    private BigDecimal price;
    private BigDecimal totalPrice;
    private Integer status;
    private List<PurchaseMrrSpecDtlsDto> specDtls;
}
