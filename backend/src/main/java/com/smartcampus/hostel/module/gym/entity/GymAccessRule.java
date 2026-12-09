package com.smartcampus.hostel.module.gym.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalTime;

@Entity
@Table(name = "gym_access_rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GymAccessRule extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rule_name", nullable = false, length = 100)
    private String ruleName;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "end_time_exclusive", nullable = false)
    @Builder.Default
    private boolean endTimeExclusive = true;

    @Column(name = "eligible_years", nullable = false, length = 40)
    private String eligibleYears; // Comma-separated e.g. "1,2,3,4" or "2,3,4"

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(length = 255)
    private String description;

    @Column(name = "updated_by")
    private Long updatedBy;
}
