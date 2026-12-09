package com.smartcampus.hostel.module.complaint.repository;

import com.smartcampus.hostel.module.complaint.entity.Complaint;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    Page<Complaint> findByResidentIdOrderByCreatedAtDesc(Long residentId, Pageable pageable);
    Page<Complaint> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
    Page<Complaint> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByStatusIn(List<String> statuses);
    long countByStatus(String status);
}
