package com.smartcampus.hostel.module.hostel.entity;

import com.smartcampus.hostel.common.BaseEntity;
import com.smartcampus.hostel.module.resident.entity.Resident;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "room_allocations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomAllocation extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "resident_id", nullable = false)
    private Resident resident;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "bed_id", nullable = false)
    private Bed bed;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "hostel_id", nullable = false)
    private Hostel hostel;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "ACTIVE";

    @Column(name = "allocated_at", nullable = false)
    @Builder.Default
    private Instant allocatedAt = Instant.now();

    @Column(name = "vacated_at")
    private Instant vacatedAt;

    @Column(name = "transfer_reason", length = 255)
    private String transferReason;

    @Column(name = "previous_allocation_id")
    private Long previousAllocationId;

    @Column(name = "allocated_by")
    private Long allocatedBy;
}
