package com.smartcampus.hostel.module.hostel.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "rooms")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Room extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "floor_id", nullable = false)
    private Floor floor;

    @Column(name = "room_number", nullable = false, length = 30)
    private String roomNumber;

    @Column(name = "room_type", nullable = false, length = 30)
    @Builder.Default
    private String roomType = "DOUBLE";

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "ACTIVE";

    @Column(length = 255)
    private String amenities;
}
