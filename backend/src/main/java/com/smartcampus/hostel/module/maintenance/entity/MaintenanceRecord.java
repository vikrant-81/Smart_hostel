package com.smartcampus.hostel.module.maintenance.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "maintenance_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MaintenanceRecord {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "work_order_id", nullable = false)
    private Long workOrderId;
    @Column(name = "room_id")
    private Long roomId;
    @Column(name = "asset_id")
    private Long assetId;
    @Column(name = "performed_by", nullable = false)
    private Long performedBy;
    @Column(nullable = false, length = 500)
    private String summary;
    @Column(name = "parts_cost", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal partsCost = BigDecimal.ZERO;
    @Column(name = "performed_at", nullable = false)
    @Builder.Default
    private Instant performedAt = Instant.now();
    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}
