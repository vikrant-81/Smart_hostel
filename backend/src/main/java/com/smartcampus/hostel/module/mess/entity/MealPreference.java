package com.smartcampus.hostel.module.mess.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "meal_preferences")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MealPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "resident_id", nullable = false, unique = true)
    private Long residentId;

    @Column(name = "dietary_type", nullable = false, length = 30)
    @Builder.Default
    private String dietaryType = "VEG";

    @Column(length = 255)
    private String allergies;

    @Column(length = 255)
    private String notes;

    @Column(name = "updated_at", nullable = false)
    @Builder.Default
    private Instant updatedAt = Instant.now();
}
