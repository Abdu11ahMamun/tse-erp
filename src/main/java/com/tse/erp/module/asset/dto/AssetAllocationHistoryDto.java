package com.tse.erp.module.asset.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetAllocationHistoryDto {

    private Long id;
    private Long bgId;
    private Long buId;
    private Long assetBookId;
    private String allocationType;
    private Long allocationRefId;
    private String referenceName;
    private String usagesStatus;
    private String assetCondition;
    private LocalDate fromDate;
    private LocalDate toDate;
    private String duration;
    private String assetStatus;

    // Audit Info
    private Long createdUserId;
    private Long createdEmpId;
    private LocalDateTime createdDatetime;
    private Long updatedUserId;
    private Long updatedEmpId;
    private LocalDateTime updatedDatetime;
    private String createdApp;
    private String updatedApp;
    private Integer status;
}
