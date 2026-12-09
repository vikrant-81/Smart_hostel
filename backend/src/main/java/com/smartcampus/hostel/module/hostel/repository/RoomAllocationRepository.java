package com.smartcampus.hostel.module.hostel.repository;

import com.smartcampus.hostel.module.hostel.entity.RoomAllocation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoomAllocationRepository extends JpaRepository<RoomAllocation, Long> {
    Optional<RoomAllocation> findByResidentIdAndStatus(Long residentId, String status);
    boolean existsByResidentIdAndStatus(Long residentId, String status);
    boolean existsByBedIdAndStatus(Long bedId, String status);
    List<RoomAllocation> findByResidentIdOrderByAllocatedAtDesc(Long residentId);
    Page<RoomAllocation> findByStatusOrderByAllocatedAtDesc(String status, Pageable pageable);
    Page<RoomAllocation> findAllByOrderByAllocatedAtDesc(Pageable pageable);
    long countByStatus(String status);
    long countByHostelIdAndStatus(Long hostelId, String status);
}
