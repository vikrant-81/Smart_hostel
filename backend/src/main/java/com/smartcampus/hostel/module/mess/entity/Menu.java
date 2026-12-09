package com.smartcampus.hostel.module.mess.entity;

import com.smartcampus.hostel.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "menus")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Menu extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "menu_date", nullable = false)
    private LocalDate menuDate;

    @Column(name = "hostel_id")
    private Long hostelId;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(name = "holiday_flag", nullable = false)
    @Builder.Default
    private boolean holidayFlag = false;

    @Column(name = "holiday_note", length = 255)
    private String holidayNote;

    @Column(nullable = false)
    @Builder.Default
    private boolean published = true;

    @Column(name = "created_by")
    private Long createdBy;
}
