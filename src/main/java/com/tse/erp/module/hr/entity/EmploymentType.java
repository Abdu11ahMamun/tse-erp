package com.tse.erp.module.hr.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "hr_employment_type")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmploymentType extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bg_id")
    private Long bgId;

    @Column(name = "bu_id")
    private Long buId;

    // ET / WS / PS / ES
    @Column(name = "category", length = 2)
    private String category;

    @Column(name = "type_name", nullable = false, length = 150)
    private String typeName;

    @Column(name = "short_name", length = 100)
    private String shortName;

    @Column(name = "sort_order", precision = 12, scale = 4)
    private BigDecimal sortOrder;

    // Boolean wrapper: JSON key "isDateFieldRequired" thik thake
    @Column(name = "is_date_field_required", nullable = false,
            columnDefinition = "TINYINT(1) NOT NULL DEFAULT 0")
    private Boolean isDateFieldRequired;

    @Column(name = "date_field_label", length = 100)
    private String dateFieldLabel;
}
