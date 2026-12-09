package com.smartcampus.hostel.module.event.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Event extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 150)
    private String title;
    @Column(nullable = false, length = 60)
    private String category;
    @Column(nullable = false, length = 1000)
    private String description;
    @Column(nullable = false, length = 150)
    private String venue;
    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;
    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;
    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;
    @Column(nullable = false)
    private int capacity;
    @Column(name = "capacity_policy", nullable = false, length = 20)
    @Builder.Default
    private String capacityPolicy = "BLOCK"; // BLOCK or WAITLIST
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "UPCOMING";
    @Column(length = 500)
    private String announcement;
    @Column(name = "created_by")
    private Long createdBy;
}
