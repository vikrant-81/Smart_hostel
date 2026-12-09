package com.smartcampus.hostel.module.maintenance.repository;

import com.smartcampus.hostel.module.maintenance.entity.MaintenanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, Long> {
    List<MaintenanceRecord> findByWorkOrderIdOrderByPerformedAtDesc(Long workOrderId);
    List<MaintenanceRecord> findTop50ByOrderByPerformedAtDesc();
}
