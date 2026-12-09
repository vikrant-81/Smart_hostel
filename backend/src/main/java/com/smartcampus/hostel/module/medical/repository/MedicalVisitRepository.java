package com.smartcampus.hostel.module.medical.repository;

import com.smartcampus.hostel.module.medical.entity.MedicalVisit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalVisitRepository extends JpaRepository<MedicalVisit, Long> {
    Page<MedicalVisit> findByResidentIdOrderByVisitDateDesc(Long residentId, Pageable pageable);
    Page<MedicalVisit> findAllByOrderByVisitDateDesc(Pageable pageable);
    long countByEmergencyTrue();
}
