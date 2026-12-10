package com.tse.erp.module.purchase.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "purchase_material_rcv_dtls")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseMaterialRcvDtls extends BaseEntity {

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

    // fk; table: purchase_material_rcv
    @Column(name = "purchase_material_rcv_id", nullable = false)
    private Long purchaseMaterialRcvId;

    // fk; table: purchase_order_dtls
    @Column(name = "purchase_order_dtls_id")
    private Long purchaseOrderDtlsId;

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

    @Column(name = "balance_qty", precision = 18, scale = 4)
    private BigDecimal balanceQty;

    @Column(name = "price", precision = 18, scale = 4)
    private BigDecimal price;

    @Column(name = "total_price", precision = 18, scale = 2)
    private BigDecimal totalPrice;
}
