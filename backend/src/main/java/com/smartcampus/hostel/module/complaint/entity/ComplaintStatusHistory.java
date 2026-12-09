package com.smartcampus.hostel.module.complaint.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "complaint_status_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComplaintStatusHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "complaint_id", nullable = false)
    private Complaint complaint;
    @Column(name = "from_status", length = 30)
    private String fromStatus;
    @Column(name = "to_status", nullable = false, length = 30)
    private String toStatus;
    @Column(name = "changed_by", nullable = false)
    private Long changedBy;
    @Column(length = 300)
    private String comment;
    @Column(name = "changed_at", nullable = false)
    @Builder.Default
    private Instant changedAt = Instant.now();
}
