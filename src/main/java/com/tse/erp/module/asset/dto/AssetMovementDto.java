package com.tse.erp.module.asset.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetMovementDto {

    private Long id;
    private Long bgId;
    private Long buId;
    private Long assetBookId;
    private String assetNo;
    private String assetItemName;
    private String movementType;

    // Current Allocation Info (p_*)
    @JsonProperty("pAllocationType")
    private String pAllocationType;
    @JsonProperty("pAllocationRefId")
    private Long pAllocationRefId;
    @JsonProperty("pAllocationRefName")
    private String pAllocationRefName;
    @JsonProperty("pUsageStatus")
    private String pUsageStatus;
    @JsonProperty("pAssetCondition")
    private String pAssetCondition;
    @JsonProperty("pAssetStatus")
    private String pAssetStatus;
    @JsonProperty("pAllocationDate")
    private LocalDate pAllocationDate;

    // New Allocation Info (m_*)
    @JsonProperty("mAllocationType")
    private String mAllocationType;
    @JsonProperty("mAllocationRefId")
    private Long mAllocationRefId;
    @JsonProperty("mAllocationRefName")
    private String mAllocationRefName;
    @JsonProperty("mUsageStatus")
    private String mUsageStatus;
    @JsonProperty("mAssetCondition")
    private String mAssetCondition;
    @JsonProperty("mAssetStatus")
    private String mAssetStatus;
    @JsonProperty("mAllocationDate")
    private LocalDate mAllocationDate;

    private String remarks;
    private String assetApprovalStatus;
    private String assetMovementApvStatus;

    // Audit & Status
    private Integer status;
    private Long createdUserId;
    private Long createdEmpId;
    private LocalDateTime createdDatetime;
    private Long updatedUserId;
    private Long updatedEmpId;
    private LocalDateTime updatedDatetime;
    private String createdApp;
    private String updatedApp;
}
