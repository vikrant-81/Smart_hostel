package com.smartcampus.hostel.module.resident.repository;

import com.smartcampus.hostel.module.resident.entity.LeaveRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    Page<LeaveRequest> findByResidentIdOrderByCreatedAtDesc(Long residentId, Pageable pageable);
    Page<LeaveRequest> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
    Page<LeaveRequest> findAllByOrderByCreatedAtDesc(Pageable pageable);
    List<LeaveRequest> findByStatusIn(List<String> statuses);
    long countByStatus(String status);
}
