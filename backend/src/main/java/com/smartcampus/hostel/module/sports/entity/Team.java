package com.smartcampus.hostel.module.sports.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "teams")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Team extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 120)
    private String name;
    @Column(name = "sport_type", nullable = false, length = 60)
    private String sportType;
    @Column(name = "captain_resident_id")
    private Long captainResidentId;
    @Column(name = "coach_name", length = 120)
    private String coachName;
}
