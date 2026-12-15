package com.tse.erp.module.purchase.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "purchase_order_terms_cond_map",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_po_terms_cond_map_po_code",
                columnNames = {"purchase_order_id", "term_condition_code"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrderTermsCondMap extends BaseEntity {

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

    // fk; table: purchase_order
    @Column(name = "purchase_order_id", nullable = false)
    private Long purchaseOrderId;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @Column(name = "term_condition_code", length = 100)
    private String termConditionCode;

    @Column(name = "term_condition", columnDefinition = "TEXT")
    private String termCondition;
}
