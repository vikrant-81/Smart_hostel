package com.smartcampus.hostel.module.notification.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "notices")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notice extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 2000)
    private String content;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(name = "target_role", length = 50)
    private String targetRole;

    @Column(name = "target_hostel_id")
    private Long targetHostelId;

    @Column(nullable = false)
    @Builder.Default
    private boolean pinned = false;

    @Column(name = "published_by", nullable = false)
    private Long publishedBy;

    @Column(name = "published_at", nullable = false)
    @Builder.Default
    private Instant publishedAt = Instant.now();

    @Column(name = "expires_at")
    private Instant expiresAt;
}
