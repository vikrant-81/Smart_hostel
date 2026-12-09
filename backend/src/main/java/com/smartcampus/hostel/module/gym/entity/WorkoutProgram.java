package com.smartcampus.hostel.module.gym.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "workout_programs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkoutProgram extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    @Column(name = "program_type", nullable = false, length = 50)
    private String programType;

    @Column(nullable = false, length = 30)
    private String difficulty;

    @Column(name = "duration_weeks", nullable = false)
    private int durationWeeks;

    @Column(name = "days_per_week", nullable = false)
    private int daysPerWeek;

    @Column(nullable = false, length = 600)
    private String description;

    @Column(name = "template_exercises_json", columnDefinition = "TEXT")
    private String templateExercisesJson;
}
