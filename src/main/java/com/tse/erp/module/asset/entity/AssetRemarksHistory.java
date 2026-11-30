package com.tse.erp.module.asset.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "asset_remarks_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetRemarksHistory extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // fk; table: admin_bg
    @Column(name = "bg_id", nullable = false)
    private Long bgId;

    // fk; table: admin_bu
    @Column(name = "bu_id", nullable = false)
    private Long buId;

    // fk; table: asset_book_register
    @Column(name = "asset_book_id")
    private Long assetBookId;

    @Column(name = "remarks_date")
    private LocalDate remarksDate;

    @Column(name = "remarks_in_details", columnDefinition = "TEXT")
    private String remarksInDetails;

    @Column(name = "remarks_sources", length = 100)
    private String remarksSources;
}
