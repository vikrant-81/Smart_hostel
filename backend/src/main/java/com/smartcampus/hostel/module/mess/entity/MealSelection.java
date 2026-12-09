package com.smartcampus.hostel.module.mess.entity;

import com.smartcampus.hostel.common.BaseEntity;
import com.smartcampus.hostel.module.resident.entity.Resident;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "meal_selections", uniqueConstraints = {
        @UniqueConstraint(name = "uk_meal_selection", columnNames = {"meal_id", "resident_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MealSelection extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "meal_id", nullable = false)
    private Meal meal;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "resident_id", nullable = false)
    private Resident resident;

    @Column(name = "meal_date", nullable = false)
    private LocalDate mealDate;

    @Column(name = "meal_type", nullable = false, length = 30)
    private String mealType;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "SELECTED"; // SELECTED, CANCELLED, SERVED

    @Column(name = "override_by_staff", nullable = false)
    @Builder.Default
    private boolean overrideByStaff = false;

    @Column(name = "selected_at", nullable = false)
    @Builder.Default
    private Instant selectedAt = Instant.now();

    @Column(name = "served_at")
    private Instant servedAt;
}
