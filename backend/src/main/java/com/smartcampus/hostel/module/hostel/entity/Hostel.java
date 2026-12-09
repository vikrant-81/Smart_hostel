package com.smartcampus.hostel.module.hostel.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "hostels")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Hostel extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "hostel_type", nullable = false, length = 30)
    private String hostelType;

    @Column(length = 255)
    private String address;

    @Column(name = "warden_user_id")
    private Long wardenUserId;

    @Column(name = "total_capacity", nullable = false)
    @Builder.Default
    private int totalCapacity = 0;

    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "ACTIVE";
}
