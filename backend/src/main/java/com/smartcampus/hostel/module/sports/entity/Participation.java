package com.smartcampus.hostel.module.sports.entity;

import com.smartcampus.hostel.common.BaseEntity;
import com.smartcampus.hostel.module.resident.entity.Resident;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "participations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Participation extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private Activity activity;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "resident_id", nullable = false)
    private Resident resident;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "team_id")
    private Team team;
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "equipment_id")
    private Equipment equipment;
    @Column(name = "equipment_issued_qty", nullable = false)
    @Builder.Default
    private int equipmentIssuedQty = 0;
    @Column(name = "equipment_returned", nullable = false)
    @Builder.Default
    private boolean equipmentReturned = true;
    @Column(name = "role_in_activity", length = 80)
    private String roleInActivity;
    @Column(name = "attendance_status", nullable = false, length = 30)
    @Builder.Default
    private String attendanceStatus = "REGISTERED";
    @Column(length = 255)
    private String remarks;
}
