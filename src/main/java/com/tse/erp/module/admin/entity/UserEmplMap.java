package com.tse.erp.module.admin.entity;

import com.tse.erp.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "admin_users_empl_map")
@Getter
@Setter
@NoArgsConstructor
public class UserEmplMap extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bg_id", nullable = false)
    private Long bgId;

    @Column(name = "bu_id", nullable = false)
    private Long buId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "empl_id", nullable = false)
    private Long emplId;

    @Column(name = "valid_from_date")
    private java.time.LocalDateTime validFromDate;

    @Column(name = "valid_to_date")
    private java.time.LocalDateTime validToDate;
}
