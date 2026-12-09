package com.smartcampus.hostel.module.event.entity;

import com.smartcampus.hostel.module.resident.entity.Resident;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "event_attendances", uniqueConstraints = {
        @UniqueConstraint(name = "uk_event_att", columnNames = {"event_id", "resident_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventAttendance {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "resident_id", nullable = false)
    private Resident resident;
    @Column(nullable = false)
    @Builder.Default
    private boolean attended = true;
    @Column(name = "marked_by")
    private Long markedBy;
    @Column(name = "marked_at", nullable = false)
    @Builder.Default
    private Instant markedAt = Instant.now();
}
