package com.smartcampus.hostel.module.medical.entity;

import com.smartcampus.hostel.common.BaseEntity;
import com.smartcampus.hostel.module.resident.entity.Resident;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "medical_visits")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MedicalVisit extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "resident_id", nullable = false)
    private Resident resident;

    @Column(name = "visit_code", nullable = false, unique = true, length = 40)
    private String visitCode;

    @Column(name = "visit_date", nullable = false)
    @Builder.Default
    private Instant visitDate = Instant.now();

    @Column(nullable = false, length = 500)
    private String symptoms;

    @Column(nullable = false, length = 500)
    private String diagnosis;

    @Column(nullable = false)
    @Builder.Default
    private boolean emergency = false;

    @Column(name = "clinical_notes", length = 1000)
    private String clinicalNotes;

    @Column(name = "resident_summary", length = 500)
    private String residentSummary;

    @Column(name = "treated_by", nullable = false)
    private Long treatedBy;

    @OneToMany(mappedBy = "medicalVisit", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @Builder.Default
    private List<Prescription> prescriptions = new ArrayList<>();
}
