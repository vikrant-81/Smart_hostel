package com.smartcampus.hostel.module.sports.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "equipment")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Equipment extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "equipment_code", nullable = false, unique = true, length = 40)
    private String equipmentCode;
    @Column(nullable = false, length = 120)
    private String name;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "facility_id")
    private Facility facility;
    @Column(nullable = false, length = 60)
    private String category;
    @Column(name = "total_quantity", nullable = false)
    @Builder.Default
    private int totalQuantity = 1;
    @Column(name = "available_quantity", nullable = false)
    @Builder.Default
    private int availableQuantity = 1;
    @Column(name = "condition_status", nullable = false, length = 30)
    @Builder.Default
    private String conditionStatus = "GOOD";
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "ACTIVE";
}
