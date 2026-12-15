package com.tse.erp.module.purchase.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "purchase_req_dtls")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseReqDtls extends BaseEntity {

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

    // fk; table: purchase_req
    @Column(name = "purchase_req_id", nullable = false)
    private Long purchaseReqId;

    // fk; table: item_master
    @Column(name = "item_id", nullable = false)
    private Long itemId;

    @Column(name = "item_specification", length = 1000)
    private String itemSpecification;

    // fk; table: item_uom
    @Column(name = "item_uom_id")
    private Long itemUomId;

    @Column(name = "qty", precision = 18, scale = 4)
    private BigDecimal qty;

    @Column(name = "required_date")
    private LocalDate requiredDate;

    @Column(name = "priority", length = 50)
    private String priority;
}
