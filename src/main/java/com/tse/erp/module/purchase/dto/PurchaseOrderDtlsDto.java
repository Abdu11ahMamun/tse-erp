package com.tse.erp.module.purchase.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrderDtlsDto {

    private Long id;
    private Long purchaseOrderId;
    private Long purchaseReqId;
    private Long purchaseReqDtlsId;
    private String purchaseReqNo;
    private Long itemId;
    private String itemName;
    private Integer isAssetItem;
    private String itemSpecification;
    private Long itemUomId;
    private String itemUomName;
    private BigDecimal qty;
    private BigDecimal receivedQty;
    private BigDecimal remainingQty;
    private BigDecimal price;
    private BigDecimal totalPrice;
    private Integer status;
    private List<PurchaseOrderSpecDtlsDto> specDtls;
}
