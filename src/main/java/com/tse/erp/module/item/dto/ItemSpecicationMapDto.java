package com.tse.erp.module.item.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemSpecicationMapDto {

    private Long id;
    private Long bgId;
    private Long buId;
    private Long itemMasterId;
    private Long itemSpecId;
    private String itemSpecName;
    private Integer sortOrder;
    private String isWarGuarApplicable;
    private String warGuarDetails;
    private Integer warGuarNoOfDays;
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
}
