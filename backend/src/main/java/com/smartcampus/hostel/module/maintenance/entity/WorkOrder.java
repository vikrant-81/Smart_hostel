package com.smartcampus.hostel.module.maintenance.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "work_orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkOrder extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "work_order_number", nullable = false, unique = true, length = 40)
    private String workOrderNumber;
    @Column(name = "complaint_id")
    private Long complaintId;
    @Column(name = "room_id")
    private Long roomId;
    @Column(name = "asset_id")
    private Long assetId;
    @Column(name = "hostel_id")
    private Long hostelId;
    @Column(name = "work_type", nullable = false, length = 30)
    @Builder.Default
    private String workType = "CORRECTIVE"; // CORRECTIVE, PREVENTIVE
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String priority = "MEDIUM";
    @Column(nullable = false, length = 150)
    private String title;
    @Column(name = "issue_description", nullable = false, length = 1000)
    private String issueDescription;
    @Column(name = "assigned_to_user_id")
    private Long assignedToUserId;
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "OPEN"; // OPEN, ASSIGNED, IN_PROGRESS, COMPLETED, CANCELLED
    @Column(name = "parts_used", length = 400)
    private String partsUsed;
    @Column(name = "cost_amount", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal costAmount = BigDecimal.ZERO;
    @Column(name = "completion_notes", length = 1000)
    private String completionNotes;
    @Column(name = "scheduled_date")
    private LocalDate scheduledDate;
    @Column(name = "started_at")
    private Instant startedAt;
    @Column(name = "completed_at")
    private Instant completedAt;
    @Column(name = "created_by")
    private Long createdBy;
}
