package com.smartcampus.hostel.module.utility.repository;

import com.smartcampus.hostel.module.utility.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UtilityMeterRepository extends JpaRepository<UtilityMeter, Long> {
    boolean existsByMeterCode(String meterCode);
    List<UtilityMeter> findByUtilityType(String utilityType);
}
