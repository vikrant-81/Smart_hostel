package com.smartcampus.hostel.module.sports.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "facilities")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Facility extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 40)
    private String code;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(name = "facility_type", nullable = false, length = 50)
    private String facilityType;
    @Column(nullable = false, length = 150)
    private String location;
    @Column(nullable = false)
    @Builder.Default
    private int capacity = 20;
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "ACTIVE";
}
