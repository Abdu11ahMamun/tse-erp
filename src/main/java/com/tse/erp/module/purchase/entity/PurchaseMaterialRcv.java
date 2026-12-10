package com.tse.erp.module.purchase.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "purchase_material_rcv")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseMaterialRcv extends BaseEntity {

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

    @Column(name = "mr_date")
    private LocalDate mrDate;

    @Column(name = "mr_no", length = 50)
    private String mrNo;

    // fk; table: hr_employee
    @Column(name = "mr_by")
    private Long mrBy;

    @Column(name = "reference_type", length = 50)
    private String referenceType;

    // fk; table: purchase_order
    @Column(name = "purchase_order_id")
    private Long purchaseOrderId;

    @Column(name = "po_no", length = 100)
    private String poNo;

    // fk; table: item_store
    @Column(name = "item_store_id")
    private Long itemStoreId;

    @Column(name = "rack", length = 100)
    private String rack;

    @Column(name = "bin", length = 100)
    private String bin;

    // fk; table: afm_supplier_info
    @Column(name = "supplier_id")
    private Long supplierId;

    @Column(name = "supplier_address", length = 500)
    private String supplierAddress;

    @Column(name = "challan_no", length = 100)
    private String challanNo;

    @Column(name = "challan_date")
    private LocalDate challanDate;

    @Column(name = "gate_pass_no", length = 100)
    private String gatePassNo;

    @Column(name = "gate_pass_date")
    private LocalDate gatePassDate;

    @Column(name = "remarks", length = 1000)
    private String remarks;
}
