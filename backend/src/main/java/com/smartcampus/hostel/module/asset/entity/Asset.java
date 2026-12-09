package com.smartcampus.hostel.module.asset.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "assets")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Asset extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "asset_code", nullable = false, unique = true, length = 50)
    private String assetCode;
    @Column(nullable = false, length = 150)
    private String name;
    @Column(nullable = false, length = 50)
    private String category; // BED, TABLE, CHAIR, FAN, COMPUTER, APPLIANCE, SPORTS_EQUIPMENT, MEDICAL_EQUIPMENT, OTHER
    @Column(name = "hostel_id")
    private Long hostelId;
    @Column(name = "room_id")
    private Long roomId;
    @Column(name = "location_label", nullable = false, length = 150)
    private String locationLabel;
    @Column(name = "condition_status", nullable = false, length = 30)
    @Builder.Default
    private String conditionStatus = "GOOD";
    @Column(name = "lifecycle_status", nullable = false, length = 30)
    @Builder.Default
    private String lifecycleStatus = "AVAILABLE"; // AVAILABLE, ASSIGNED, UNDER_MAINTENANCE, RETIRED
    @Column(name = "assigned_to_resident_id")
    private Long assignedToResidentId;
    @Column(name = "purchase_date")
    private LocalDate purchaseDate;
    @Column(name = "purchase_cost", precision = 12, scale = 2)
    private BigDecimal purchaseCost;
    @Column(name = "serial_number", length = 100)
    private String serialNumber;
}
