package com.smartcampus.hostel.module.utility.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "utility_meters")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UtilityMeter extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "meter_code", nullable = false, unique = true, length = 50)
    private String meterCode;
    @Column(name = "utility_type", nullable = false, length = 30)
    private String utilityType; // ELECTRICITY or WATER
    @Column(name = "hostel_id", nullable = false)
    private Long hostelId;
    @Column(name = "building_id")
    private Long buildingId;
    @Column(name = "location_description", nullable = false, length = 150)
    private String locationDescription;
    @Column(nullable = false, length = 20)
    private String unit; // KWH or KL
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "ACTIVE";
}
