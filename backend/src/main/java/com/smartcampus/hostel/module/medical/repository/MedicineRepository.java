package com.smartcampus.hostel.module.medical.repository;

import com.smartcampus.hostel.module.medical.entity.Medicine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface MedicineRepository extends JpaRepository<Medicine, Long> {
    boolean existsByMedicineCode(String code);

    @Query("SELECT m FROM Medicine m WHERE m.currentStock <= m.reorderLevel")
    List<Medicine> findLowStockMedicines();

    @Query("SELECT m FROM Medicine m WHERE m.expiryDate IS NOT NULL AND m.expiryDate <= :cutoff")
    List<Medicine> findExpiringSoon(LocalDate cutoff);
}
