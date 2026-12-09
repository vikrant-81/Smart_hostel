package com.smartcampus.hostel.module.mess.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "meal_counts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MealCount {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "meal_id", nullable = false, unique = true)
    private Meal meal;

    @Column(name = "meal_date", nullable = false)
    private LocalDate mealDate;

    @Column(name = "meal_type", nullable = false, length = 30)
    private String mealType;

    @Column(name = "selected_count", nullable = false)
    @Builder.Default
    private int selectedCount = 0;

    @Column(name = "prepared_quantity", nullable = false)
    @Builder.Default
    private int preparedQuantity = 0;

    @Column(name = "served_quantity", nullable = false)
    @Builder.Default
    private int servedQuantity = 0;

    @Column(name = "computed_at", nullable = false)
    @Builder.Default
    private Instant computedAt = Instant.now();

    @Column(name = "updated_by")
    private Long updatedBy;
}
