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
public class AssetRemarksHistoryDto {

    private Long id;
    private Long bgId;
    private Long buId;
    private Long assetBookId;
    private LocalDate remarksDate;
    private String remarksInDetails;
    private String remarksSources;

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
