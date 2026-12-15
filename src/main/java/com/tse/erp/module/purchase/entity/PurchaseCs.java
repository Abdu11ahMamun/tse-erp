package com.tse.erp.module.purchase.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "purchase_cs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseCs extends BaseEntity {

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

    @Column(name = "cs_date")
    private LocalDate csDate;

    @Column(name = "cs_no", length = 50)
    private String csNo;

    // fk; table: item_store
    @Column(name = "item_store_id")
    private Long itemStoreId;

    @Column(name = "reference_type", length = 50)
    private String referenceType;

    // fk; table: purchase_req (comma-separated requisition IDs for multiselect)
    @Column(name = "purchase_req_id", length = 500)
    private String purchaseReqId;

    @Column(name = "purchase_type", length = 50)
    private String purchaseType;

    @Column(name = "mode_of_payment", length = 100)
    private String modeOfPayment;

    @Column(name = "currency", length = 50)
    private String currency;

    @Column(name = "rate", precision = 18, scale = 4)
    private BigDecimal rate;

    @Column(name = "ttl_amount_before_discount", precision = 18, scale = 2)
    private BigDecimal ttlAmountBeforeDiscount;

    @Column(name = "discount_per", precision = 18, scale = 2)
    private BigDecimal discountPer;

    @Column(name = "discount_amount", precision = 18, scale = 2)
    private BigDecimal discountAmount;

    @Column(name = "vat_per", precision = 18, scale = 2)
    private BigDecimal vatPer;

    @Column(name = "vat_amount", precision = 18, scale = 2)
    private BigDecimal vatAmount;

    @Column(name = "delivery_charge", precision = 18, scale = 2)
    private BigDecimal deliveryCharge;

    @Column(name = "others_amount", precision = 18, scale = 2)
    private BigDecimal othersAmount;

    @Column(name = "net_amount", precision = 18, scale = 2)
    private BigDecimal netAmount;

    @Column(name = "remarks", length = 1000)
    private String remarks;

    @Builder.Default
    @Column(name = "cs_approval_status", length = 50, nullable = false, columnDefinition = "VARCHAR(50) DEFAULT 'Draft'")
    private String csApprovalStatus = "Draft";
}
