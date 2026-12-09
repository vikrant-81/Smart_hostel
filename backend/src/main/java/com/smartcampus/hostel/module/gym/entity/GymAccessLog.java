package com.smartcampus.hostel.module.gym.entity;

import com.smartcampus.hostel.module.resident.entity.Resident;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalTime;

@Entity
@Table(name = "gym_access_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GymAccessLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "resident_id", nullable = false)
    private Resident resident;

    @Column(name = "academic_year", nullable = false)
    private int academicYear;

    @Column(name = "checked_at", nullable = false)
    @Builder.Default
    private Instant checkedAt = Instant.now();

    @Column(name = "local_time_checked", nullable = false)
    private LocalTime localTimeChecked;

    @Column(nullable = false, length = 20)
    private String decision; // ALLOWED or NOT_ALLOWED

    @Column(name = "matched_rule_id")
    private Long matchedRuleId;

    @Column(nullable = false, length = 255)
    private String reason;

    @Column(name = "checked_by_user_id")
    private Long checkedByUserId;
}
