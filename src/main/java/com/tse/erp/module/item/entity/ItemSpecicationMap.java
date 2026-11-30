package com.tse.erp.module.item.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "item_specication_map")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemSpecicationMap extends BaseEntity {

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

    // fk; table: item_master
    @Column(name = "item_master_id", nullable = false)
    private Long itemMasterId;

    // fk; table: item_specification
    @Column(name = "item_spec_id", nullable = false)
    private Long itemSpecId;

    @Column(name = "sort_order")
    private Integer sortOrder;
}
