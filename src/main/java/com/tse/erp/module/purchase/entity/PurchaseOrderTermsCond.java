package com.tse.erp.module.purchase.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "purchase_order_terms_cond")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrderTermsCond extends BaseEntity {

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

    @Column(name = "sort_order")
    private Integer sortOrder;

    @Column(name = "term_condition_code", length = 100)
    private String termConditionCode;

    @Column(name = "term_condition", columnDefinition = "TEXT")
    private String termCondition;
}
