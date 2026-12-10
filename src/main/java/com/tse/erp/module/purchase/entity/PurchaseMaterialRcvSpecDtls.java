package com.tse.erp.module.purchase.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "purchase_material_rcv_spec_dtls")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseMaterialRcvSpecDtls extends BaseEntity {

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

    // fk; table: purchase_material_rcv_dtls
    @Column(name = "purchase_material_rcv_dtls_id", nullable = false)
    private Long purchaseMaterialRcvDtlsId;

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
}
