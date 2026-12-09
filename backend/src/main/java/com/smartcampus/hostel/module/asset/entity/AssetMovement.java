package com.smartcampus.hostel.module.asset.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "asset_movements")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssetMovement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;
    @Column(name = "movement_type", nullable = false, length = 30)
    private String movementType; // ISSUE, RETURN, TRANSFER, RETIRE
    @Column(name = "from_location", length = 150)
    private String fromLocation;
    @Column(name = "to_location", length = 150)
    private String toLocation;
    @Column(name = "resident_id")
    private Long residentId;
    @Column(length = 255)
    private String remarks;
    @Column(name = "moved_by", nullable = false)
    private Long movedBy;
    @Column(name = "moved_at", nullable = false)
    @Builder.Default
    private Instant movedAt = Instant.now();
}
