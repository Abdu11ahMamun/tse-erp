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
public class ItemMasterResponseDto {

    private Long id;
    private Long bgId;
    private String groupName;
    private Long buId;
    private String businessUnitName;

    private String itemName;
    private String itemCode;
    private Long uomId;
    private String uomName;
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
    private String depriciationMethodName;
    private Integer usefulLife;
    private BigDecimal depreciationRate;
    private String depreciationFrequency;
    private String assetNature;
    private Long assetOwnerId;
    private String assetOwnerName;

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
    private String itemCategoryName;
    private Long itemBrandId;
    private String itemBrandName;
    private String itemStoreId;
    private String itemStoreName;
    private String itemWarehouseId;
    private String itemWarehouseName;

    private Integer status;

    // Audit Info
    private Long createdUserId;
    private String createdUserName;
    private Long createdEmpId;
    private String createdEmpName;
    private LocalDateTime createdDatetime;
    private String createdApp;

    private Long updatedUserId;
    private String updatedUserName;
    private Long updatedEmpId;
    private String updatedEmpName;
    private LocalDateTime updatedDatetime;
    private String updatedApp;

    private java.util.List<ItemSpecicationMapDto> itemSpecifications;
    private java.util.List<ItemMasterSetDto> itemSets;
    private java.util.List<ItemMasterAttributeRateDto> itemAttributeRates;
    private java.util.List<ItemMasterSalesRateDto> itemSalesRates;
}
