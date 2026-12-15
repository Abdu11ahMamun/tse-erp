package com.tse.erp.module.asset.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "asset_book_item_spec")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetBookItemSpec extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bg_id")
    private Long bgId;

    @Column(name = "bu_id")
    private Long buId;

    // fk; table: asset_book_register
    @Column(name = "asset_book_id", nullable = false)
    private Long assetBookId;

    @Column(name = "sl_no")
    private Integer slNo;

    // fk; table: asset_item
    @Column(name = "asset_item_id", nullable = false)
    private Long assetItemId;

    // fk; table: asset_lookup_value
    @Column(name = "item_spec_id", nullable = false)
    private Long itemSpecId;

    @Column(name = "item_spec_value", length = 500)
    private String itemSpecValue;

    @Column(name = "is_required")
    private Integer isRequired;

    @Column(name = "is_war_guar_applicable", length = 20, columnDefinition = "VARCHAR(20) DEFAULT 'None'")
    private String isWarGuarApplicable;

    @Column(name = "war_guar_details", columnDefinition = "TEXT")
    private String warGuarDetails;

    @Column(name = "war_guar_no_of_days")
    private Integer warGuarNoOfDays;
}
