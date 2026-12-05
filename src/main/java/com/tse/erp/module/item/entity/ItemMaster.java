package com.tse.erp.module.item.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "item_master")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemMaster extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "bg_id", nullable = false)
    private Long bgId;

    @Column(name = "bu_id", nullable = false)
    private Long buId;

    @Column(name = "item_name", nullable = false, length = 255)
    private String itemName;

    @Column(name = "item_code", length = 50)
    private String itemCode;

    // fk; table: item_uom
    @Column(name = "uom_id")
    private Long uomId;

    @Column(name = "is_asset_item", columnDefinition = "TINYINT DEFAULT 0")
    private Integer isAssetItem;

    @Column(name = "is_sales_item", columnDefinition = "TINYINT DEFAULT 0")
    private Integer isSalesItem;

    @Column(name = "sales_rate_type", length = 30)
    private String salesRateType;

    @Column(name = "sales_warranty", columnDefinition = "TINYINT DEFAULT 0")
    private Integer salesWarranty;

    @Column(name = "sales_guarantee", columnDefinition = "TINYINT DEFAULT 0")
    private Integer salesGuarantee;

    @Column(name = "warranty_days", length = 100)
    private String warrantyDays;

    @Column(name = "warranty_criteria", columnDefinition = "TEXT")
    private String warrantyCriteria;

    @Column(name = "guarantee_days", length = 100)
    private String guaranteeDays;

    @Column(name = "guarantee_criteria", columnDefinition = "TEXT")
    private String guaranteeCriteria;

    @Column(name = "is_import_item", columnDefinition = "TINYINT DEFAULT 0")
    private Integer isImportItem;

    @Column(name = "is_set_item", columnDefinition = "TINYINT DEFAULT 0")
    private Integer isSetItem;

    // fk; table: asset_lookup_value
    @Column(name = "depriciation_method_id")
    private Long depriciationMethodId;

    @Column(name = "useful_life")
    private Integer usefulLife;

    @Column(name = "depreciation_rate", precision = 18, scale = 2)
    private BigDecimal depreciationRate;

    @Column(name = "depreciation_frequency", length = 50)
    private String depreciationFrequency;

    @Column(name = "asset_nature", length = 50)
    private String assetNature;

    // fk; table: hr_dept (via hr_dept_group.dept_id)
    @Column(name = "asset_owner_id")
    private Long assetOwnerId;

    @Column(name = "hs_code", length = 50)
    private String hsCode;

    @Column(name = "vat_rate_per", precision = 18, scale = 2)
    private BigDecimal vatRatePer;

    @Column(name = "custom_duty_rate_per", precision = 18, scale = 2)
    private BigDecimal customDutyRatePer;

    @Column(name = "supplementary_duty_per", precision = 18, scale = 2)
    private BigDecimal supplementaryDutyPer;

    @Column(name = "regulatory_duty_per", precision = 18, scale = 2)
    private BigDecimal regulatoryDutyPer;

    @Column(name = "advance_tax_per", precision = 18, scale = 2)
    private BigDecimal advanceTaxPer;

    @Column(name = "advance_income_tax_per", precision = 18, scale = 2)
    private BigDecimal advanceIncomeTaxPer;

    @Column(name = "opening_date")
    private LocalDate openingDate;

    @Column(name = "opening_qty", precision = 18, scale = 4)
    private BigDecimal openingQty;

    @Column(name = "opening_stock_value", precision = 18, scale = 2)
    private BigDecimal openingStockValue;

    @Column(name = "min_stock_level", precision = 18, scale = 4)
    private BigDecimal minStockLevel;

    @Column(name = "max_stock_level", precision = 18, scale = 4)
    private BigDecimal maxStockLevel;

    @Column(name = "reorder_level", precision = 18, scale = 4)
    private BigDecimal reorderLevel;

    @Column(name = "is_barch_tracking", columnDefinition = "TINYINT DEFAULT 0")
    private Integer isBarchTracking;

    // fk; table: item_category
    @Column(name = "item_category_id")
    private Long itemCategoryId;

    // fk; table: item_brand
    @Column(name = "item_brand_id")
    private Long itemBrandId;

    // fk; table: item_store (comma-separated store IDs for multiselect)
    @Column(name = "item_store_id", length = 500)
    private String itemStoreId;

    // fk; table: item_warehouse (comma-separated warehouse IDs for multiselect)
    @Column(name = "item_warehouse_id", length = 500)
    private String itemWarehouseId;
}
