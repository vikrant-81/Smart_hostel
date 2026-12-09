package com.smartcampus.hostel.module.mess.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "wastage_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WastageRecord extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "meal_id", nullable = false)
    private Meal meal;

    @Column(name = "meal_date", nullable = false)
    private LocalDate mealDate;

    @Column(name = "meal_type", nullable = false, length = 30)
    private String mealType;

    @Column(name = "prepared_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal preparedKg;

    @Column(name = "served_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal servedKg;

    @Column(name = "wastage_kg", nullable = false, precision = 10, scale = 2)
    private BigDecimal wastageKg;

    @Column(length = 255)
    private String reason;

    @Column(name = "recorded_by")
    private Long recordedBy;

    @Column(name = "recorded_at", nullable = false)
    @Builder.Default
    private Instant recordedAt = Instant.now();
}
