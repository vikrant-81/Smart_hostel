package com.smartcampus.hostel.module.utility.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "utility_expenses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UtilityExpense extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "meter_id", nullable = false)
    private UtilityMeter meter;
    @Column(name = "utility_reading_id")
    private Long utilityReadingId;
    @Column(name = "billing_month", nullable = false, length = 7)
    private String billingMonth;
    @Column(name = "rate_per_unit", nullable = false, precision = 10, scale = 2)
    private BigDecimal ratePerUnit;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "RECORDED";
    @Column(length = 255)
    private String notes;
    @Column(name = "recorded_by", nullable = false)
    private Long recordedBy;
}
