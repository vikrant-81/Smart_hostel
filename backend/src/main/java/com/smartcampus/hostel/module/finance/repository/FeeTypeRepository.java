package com.smartcampus.hostel.module.finance.repository;

import com.smartcampus.hostel.module.finance.entity.FeeType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeeTypeRepository extends JpaRepository<FeeType, Long> {
    boolean existsByCode(String code);
}
