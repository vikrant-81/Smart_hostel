package com.smartcampus.hostel.module.complaint.entity;

import com.smartcampus.hostel.common.BaseEntity;
import com.smartcampus.hostel.module.resident.entity.Resident;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "complaints")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Complaint extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "ticket_number", nullable = false, unique = true, length = 40)
    private String ticketNumber;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "resident_id", nullable = false)
    private Resident resident;
    @Column(name = "room_id")
    private Long roomId;
    @Column(nullable = false, length = 60)
    private String category;
    @Column(nullable = false, length = 20)
    @Builder.Default
    private String priority = "MEDIUM";
    @Column(nullable = false, length = 150)
    private String title;
    @Column(nullable = false, length = 1000)
    private String description;
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "OPEN"; // OPEN, ASSIGNED, IN_PROGRESS, RESOLVED, CLOSED, REOPENED
    @Column(name = "assigned_to_user_id")
    private Long assignedToUserId;
    @Column(name = "resolution_notes", length = 1000)
    private String resolutionNotes;
    @Column(name = "feedback_rating")
    private Integer feedbackRating;
    @Column(name = "feedback_comment", length = 500)
    private String feedbackComment;
    @Column(name = "resolved_at")
    private Instant resolvedAt;
    @Column(name = "closed_at")
    private Instant closedAt;
}
