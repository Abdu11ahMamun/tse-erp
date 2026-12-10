package com.tse.erp.module.purchase.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "purchase_req")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseReq extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    // fk; table: admin_bg
    @Column(name = "bg_id", nullable = false)
    private Long bgId;

    // fk; table: admin_bu
    @Column(name = "bu_id", nullable = false)
    private Long buId;

    @Column(name = "pr_date")
    private LocalDate prDate;

    @Column(name = "required_date")
    private LocalDate requiredDate;

    @Column(name = "pr_no", length = 50)
    private String prNo;

    // fk; table: hr_employee
    @Column(name = "pr_by")
    private Long prBy;

    // fk; table: item_store
    @Column(name = "item_store_id")
    private Long itemStoreId;

    @Column(name = "remarks", length = 1000)
    private String remarks;

    @Builder.Default
    @Column(name = "pr_approval_status", length = 50, nullable = false, columnDefinition = "VARCHAR(50) DEFAULT 'Draft'")
    private String prApprovalStatus = "Draft";
}
