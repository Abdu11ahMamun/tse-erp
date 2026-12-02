package com.tse.erp.module.asset.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "asset_allocation_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetAllocationHistory extends BaseEntity {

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

    @Column(name = "allocation_type", length = 50)
    private String allocationType;

    // fk; table: hr_employee or asset_location or (hr_dept, hr_dept_group)
    @Column(name = "allocation_ref_id")
    private Long allocationRefId;

    @Column(name = "usages_status", length = 50)
    private String usagesStatus;

    @Column(name = "asset_condition", length = 50)
    private String assetCondition;

    @Column(name = "from_date")
    private LocalDate fromDate;

    @Column(name = "to_date")
    private LocalDate toDate;

    @Column(name = "duration", length = 50)
    private String duration;

    @Column(name = "asset_status", length = 50)
    private String assetStatus;
}
