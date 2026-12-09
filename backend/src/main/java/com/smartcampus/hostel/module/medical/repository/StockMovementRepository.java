package com.smartcampus.hostel.module.medical.repository;

import com.smartcampus.hostel.module.medical.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    List<StockMovement> findByMedicineIdOrderByPerformedAtDesc(Long medicineId);
    List<StockMovement> findTop50ByOrderByPerformedAtDesc();
}
