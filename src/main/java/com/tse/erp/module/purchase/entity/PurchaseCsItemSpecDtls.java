package com.tse.erp.module.purchase.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "purchase_cs_item_spec_dtls")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseCsItemSpecDtls extends BaseEntity {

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

    // fk; table: purchase_cs_item_dtls
    @Column(name = "purchase_cs_item_dtls_id", nullable = false)
    private Long purchaseCsItemDtlsId;

    @Column(name = "sl_no")
    private Integer slNo;

    // fk; table: item_master
    @Column(name = "item_id")
    private Long itemId;

    // fk; table: item_specification
    @Column(name = "item_spec_id")
    private Long itemSpecId;

    @Column(name = "item_spec_value", length = 500)
    private String itemSpecValue;

    @Column(name = "is_war_guar_applicable", length = 20, columnDefinition = "VARCHAR(20) DEFAULT 'None'")
    private String isWarGuarApplicable;

    @Column(name = "war_guar_details", columnDefinition = "TEXT")
    private String warGuarDetails;

    @Column(name = "war_guar_no_of_days")
    private Integer warGuarNoOfDays;
}
