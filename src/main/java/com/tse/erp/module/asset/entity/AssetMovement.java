package com.tse.erp.module.asset.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "asset_movement")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetMovement extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // fk; table: admin_bg
    @Column(name = "bg_id", nullable = false)
    private Long bgId;

    // fk; table: admin_bu
    @Column(name = "bu_id", nullable = false)
    private Long buId;

    // fk; table: asset_book_register
    @Column(name = "asset_book_id")
    private Long assetBookId;

    @Column(name = "movement_type", length = 50)
    private String movementType;

    @Column(name = "p_allocation_type", length = 50)
    private String pAllocationType;

    // fk; table: hr_employee or asset_location or (hr_dept, hr_dept_group) or item_store
    @Column(name = "p_allocation_ref_id")
    private Long pAllocationRefId;

    @Column(name = "p_usage_status", length = 50)
    private String pUsageStatus;

    @Column(name = "p_asset_condition", length = 50)
    private String pAssetCondition;

    @Column(name = "p_asset_status", length = 50)
    private String pAssetStatus;

    @Column(name = "p_allocation_date")
    private LocalDate pAllocationDate;

    @Column(name = "m_allocation_type", length = 50)
    private String mAllocationType;

    // fk; table: hr_employee or asset_location or (hr_dept, hr_dept_group) or item_store
    @Column(name = "m_allocation_ref_id")
    private Long mAllocationRefId;

    @Column(name = "m_usage_status", length = 50)
    private String mUsageStatus;

    @Column(name = "m_asset_condition", length = 50)
    private String mAssetCondition;

    @Column(name = "m_asset_status", length = 50)
    private String mAssetStatus;

    @Column(name = "m_allocation_date")
    private LocalDate mAllocationDate;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "asset_approval_status", length = 50)
    private String assetApprovalStatus;

    @Builder.Default
    @Column(name = "asset_movement_apv_status", length = 50)
    private String assetMovementApvStatus = "Draft";
}
