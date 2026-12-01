package com.tse.erp.module.hr.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "hr_dept")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Department extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bg_id", nullable = false)
    private Long bgId;

    @Column(name = "bu_id", nullable = false)
    private Long buId;

    @Column(name = "department_name", nullable = false, length = 50)
    private String departmentName;

    @Column(name = "short_name", length = 100)
    private String shortName;

    @Column(name = "sort_order", precision = 10, scale = 2)
    private java.math.BigDecimal sortOrder;
}
