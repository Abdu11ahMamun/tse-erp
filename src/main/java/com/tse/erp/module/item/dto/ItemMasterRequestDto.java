package com.tse.erp.module.item.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemMasterRequestDto {

    private Long bgId;
    private Long buId;
    private String itemName;
    private String itemCode;
    private Long uomId;
    private Integer isAssetItem;
    private Integer isSalesItem;
    private String salesRateType;
    private Integer salesWarranty;
    private Integer salesGuarantee;
    private String warrantyDays;
    private String warrantyCriteria;
    private String guaranteeDays;
    private String guaranteeCriteria;
    private Integer isImportItem;
    private Integer isSetItem;

    private Long depriciationMethodId;
    private Integer usefulLife;
    private BigDecimal depreciationRate;
    private String depreciationFrequency;
    private String assetNature;
    private Long assetOwnerId;

    private String hsCode;
    private BigDecimal vatRatePer;
    private BigDecimal customDutyRatePer;
    private BigDecimal supplementaryDutyPer;
    private BigDecimal regulatoryDutyPer;
    private BigDecimal advanceTaxPer;
    private BigDecimal advanceIncomeTaxPer;

    private LocalDate openingDate;
    private BigDecimal openingQty;
    private BigDecimal openingStockValue;
    private BigDecimal minStockLevel;
    private BigDecimal maxStockLevel;
    private BigDecimal reorderLevel;
    private Integer isBarchTracking;

    private Long itemCategoryId;
    private Long itemBrandId;
    private String itemStoreId;
    private String itemWarehouseId;

    private Integer status;

    private java.util.List<ItemSpecicationMapDto> itemSpecifications;
    private java.util.List<ItemMasterSetDto> itemSets;
    private java.util.List<ItemMasterAttributeRateDto> itemAttributeRates;
    private java.util.List<ItemMasterSalesRateDto> itemSalesRates;
}
