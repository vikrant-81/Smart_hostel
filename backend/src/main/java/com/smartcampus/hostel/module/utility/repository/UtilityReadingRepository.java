package com.smartcampus.hostel.module.utility.repository;

import com.smartcampus.hostel.module.utility.entity.UtilityReading;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UtilityReadingRepository extends JpaRepository<UtilityReading, Long> {
    Optional<UtilityReading> findTopByMeterIdOrderByReadingDateDescIdDesc(Long meterId);
    List<UtilityReading> findByMeterIdOrderByReadingDateDescIdDesc(Long meterId);
    List<UtilityReading> findAllByOrderByReadingDateDescIdDesc();
    long countByAnomalyFlaggedTrueAndAnomalyReviewedFalse();
}
