package com.smartcampus.hostel.module.event.entity;

import com.smartcampus.hostel.common.BaseEntity;
import com.smartcampus.hostel.module.resident.entity.Resident;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "event_registrations", uniqueConstraints = {
        @UniqueConstraint(name = "uk_event_reg", columnNames = {"event_id", "resident_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventRegistration extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "resident_id", nullable = false)
    private Resident resident;
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "REGISTERED"; // REGISTERED, WAITLISTED, CANCELLED
    @Column(name = "registered_at", nullable = false)
    @Builder.Default
    private Instant registeredAt = Instant.now();
}
