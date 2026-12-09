package com.smartcampus.hostel.module.resident.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name = "outpasses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Outpass extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "resident_id", nullable = false)
    private Resident resident;

    @Column(name = "outpass_code", nullable = false, unique = true, length = 40)
    private String outpassCode;

    @Column(nullable = false, length = 300)
    private String purpose;

    @Column(nullable = false, length = 200)
    private String destination;

    @Column(name = "expected_departure", nullable = false)
    private LocalDateTime expectedDeparture;

    @Column(name = "expected_return", nullable = false)
    private LocalDateTime expectedReturn;

    @Column(name = "actual_exit_at")
    private Instant actualExitAt;

    @Column(name = "actual_return_at")
    private Instant actualReturnAt;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "PENDING_APPROVAL";

    @Column(name = "approved_by")
    private Long approvedBy;

    @Column(name = "approval_comment", length = 300)
    private String approvalComment;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "exit_verified_by")
    private Long exitVerifiedBy;

    @Column(name = "return_verified_by")
    private Long returnVerifiedBy;
}
