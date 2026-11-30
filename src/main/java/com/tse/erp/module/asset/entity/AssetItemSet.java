package com.tse.erp.module.asset.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "asset_item_set")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class AssetItemSet extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bg_id", nullable = false)
    private Long bgId;

    @Column(name = "bu_id", nullable = false)
    private Long buId;

    //asset_item table pk id inserted as foreign key
    @Column(name = "asset_item_id", nullable = false)
    private Long assetItemId;

    @Column(name = "item_id", nullable = false)
    private Long itemId;

    @Column(name = "sort_order", precision = 12, scale = 4)
    private BigDecimal sortOrder;

    @Column(name = "asset_no", length = 50, unique = true)
    private String assetNo;
}
