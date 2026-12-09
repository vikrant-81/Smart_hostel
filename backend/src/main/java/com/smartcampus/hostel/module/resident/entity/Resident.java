package com.smartcampus.hostel.module.resident.entity;

import com.smartcampus.hostel.common.BaseEntity;
import com.smartcampus.hostel.module.auth.entity.User;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "residents")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Resident extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", unique = true)
    private User user;

    @Column(name = "resident_code", nullable = false, unique = true, length = 40)
    private String residentCode;

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false, length = 30)
    private String phone;

    @Column(nullable = false, length = 20)
    private String gender;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "academic_year", nullable = false)
    private int academicYear;

    @Column(nullable = false, length = 100)
    private String program;

    @Column(nullable = false, length = 100)
    private String department;

    @Column(name = "roll_number", nullable = false, unique = true, length = 50)
    private String rollNumber;

    @Column(name = "guardian_name", nullable = false, length = 120)
    private String guardianName;

    @Column(name = "guardian_phone", nullable = false, length = 30)
    private String guardianPhone;

    @Column(name = "emergency_contact", length = 30)
    private String emergencyContact;

    @Column(length = 300)
    private String address;

    @Column(name = "eligibility_status", nullable = false, length = 30)
    @Builder.Default
    private String eligibilityStatus = "ELIGIBLE";

    @Column(name = "admission_date", nullable = false)
    private LocalDate admissionDate;

    @Column(name = "assigned_hostel_id")
    private Long assignedHostelId;

    public String getFullName() {
        return firstName + " " + lastName;
    }
}
