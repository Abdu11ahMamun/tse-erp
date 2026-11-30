package com.tse.erp.module.asset.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "asset_register_number")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetRegisterNumber extends BaseEntity {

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

    // fk; table: asset_item
    @Column(name = "asset_item_id", nullable = false)
    private Long assetItemId;

    @Column(name = "sl_no")
    private Integer slNo;

    @Column(name = "asset_number", length = 100)
    private String assetNumber;

    @Column(name = "number_type", length = 50)
    private String numberType; 
}
