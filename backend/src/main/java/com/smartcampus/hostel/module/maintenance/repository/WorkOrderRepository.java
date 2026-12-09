package com.smartcampus.hostel.module.maintenance.repository;

import com.smartcampus.hostel.module.maintenance.entity.WorkOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {
    Page<WorkOrder> findByAssignedToUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
    Page<WorkOrder> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
    Page<WorkOrder> findAllByOrderByCreatedAtDesc(Pageable pageable);
    long countByStatusIn(List<String> statuses);
}
