package com.smartcampus.hostel.module.resident.repository;

import com.smartcampus.hostel.module.resident.entity.Outpass;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OutpassRepository extends JpaRepository<Outpass, Long> {
    Optional<Outpass> findByOutpassCode(String outpassCode);
    Page<Outpass> findByResidentIdOrderByCreatedAtDesc(Long residentId, Pageable pageable);
    Page<Outpass> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
    Page<Outpass> findByStatusInOrderByExpectedDepartureAsc(List<String> statuses, Pageable pageable);
    Page<Outpass> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByStatus(String status);
}
