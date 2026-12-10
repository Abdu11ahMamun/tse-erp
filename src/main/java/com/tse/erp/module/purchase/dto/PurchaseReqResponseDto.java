package com.tse.erp.module.purchase.dto;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseReqResponseDto {

    private Long id;
    private Long bgId;
    private String groupName;
    private Long buId;
    private String businessUnitName;

    private LocalDate prDate;
    private LocalDate requiredDate;
    private String prNo;
    private Long prBy;
    private String prByName;
    private Long itemStoreId;
    private String itemStoreName;
    private String remarks;
    private String prApprovalStatus;
    private Integer status;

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

    private java.util.List<PurchaseReqDtlsDto> items;
}
