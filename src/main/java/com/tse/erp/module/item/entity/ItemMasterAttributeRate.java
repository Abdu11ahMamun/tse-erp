package com.tse.erp.module.item.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "item_master_attribute_rate")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemMasterAttributeRate extends BaseEntity {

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

    @Column(name = "item_id", nullable = false)
    private Long itemId;

    @Column(name = "attribute_id", nullable = false)
    private Long attributeId;

    @Column(name = "price", precision = 18, scale = 2)
    private BigDecimal price;

    @Column(name = "opening_stock", precision = 18, scale = 2)
    private BigDecimal openingStock;

    @Column(name = "opening_date")
    private LocalDate openingDate;
}
