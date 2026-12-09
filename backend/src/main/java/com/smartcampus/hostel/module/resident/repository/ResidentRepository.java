package com.smartcampus.hostel.module.resident.repository;

import com.smartcampus.hostel.module.resident.entity.Resident;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ResidentRepository extends JpaRepository<Resident, Long> {
    Optional<Resident> findByUserId(Long userId);
    Optional<Resident> findByResidentCode(String residentCode);
    boolean existsByResidentCode(String residentCode);
    boolean existsByEmail(String email);
    boolean existsByRollNumber(String rollNumber);

    @Query("SELECT r FROM Resident r WHERE (:q IS NULL OR LOWER(r.firstName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(r.lastName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(r.residentCode) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(r.rollNumber) LIKE LOWER(CONCAT('%', :q, '%'))) " +
           "AND (:hostelId IS NULL OR r.assignedHostelId = :hostelId) " +
           "AND (:year IS NULL OR r.academicYear = :year)")
    Page<Resident> searchResidents(@Param("q") String q,
                                   @Param("hostelId") Long hostelId,
                                   @Param("year") Integer year,
                                   Pageable pageable);
}
