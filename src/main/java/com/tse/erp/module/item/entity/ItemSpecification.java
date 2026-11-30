package com.tse.erp.module.item.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "item_specification")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemSpecification extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "bg_id", nullable = false)
    private Long bgId;

    @Column(name = "bu_id", nullable = false)
    private Long buId;

    @Column(name = "spec_name", nullable = false, length = 150)
    private String specName;

    @Column(name = "spac_code", length = 50)
    private String spacCode;

    @Column(name = "spec_code", length = 50)
    private String specCode;

    @Column(name = "sort_order", precision = 12, scale = 4)
    private BigDecimal sortOrder;

    @PrePersist
    @Override
    protected void onCreate() {
        super.onCreate();
        syncCodes();
    }

    @PreUpdate
    @Override
    protected void onUpdate() {
        super.onUpdate();
        syncCodes();
    }

    private void syncCodes() {
        if (spacCode == null && specCode != null) {
            spacCode = specCode;
        } else if (specCode == null && spacCode != null) {
            specCode = spacCode;
        }
    }
}
