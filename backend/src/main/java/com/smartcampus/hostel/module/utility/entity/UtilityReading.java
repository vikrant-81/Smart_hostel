package com.smartcampus.hostel.module.utility.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "utility_readings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UtilityReading extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "meter_id", nullable = false)
    private UtilityMeter meter;
    @Column(name = "reading_date", nullable = false)
    private LocalDate readingDate;
    @Column(name = "billing_month", nullable = false, length = 7)
    private String billingMonth; // YYYY-MM
    @Column(name = "previous_reading", nullable = false, precision = 12, scale = 2)
    private BigDecimal previousReading;
    @Column(name = "current_reading", nullable = false, precision = 12, scale = 2)
    private BigDecimal currentReading;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal consumption;
    @Column(name = "anomaly_flagged", nullable = false)
    @Builder.Default
    private boolean anomalyFlagged = false;
    @Column(name = "anomaly_reason", length = 255)
    private String anomalyReason;
    @Column(name = "anomaly_reviewed", nullable = false)
    @Builder.Default
    private boolean anomalyReviewed = false;
    @Column(name = "recorded_by", nullable = false)
    private Long recordedBy;
}
