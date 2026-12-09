package com.smartcampus.hostel.module.hostel.repository;

import com.smartcampus.hostel.module.hostel.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HostelRepository extends JpaRepository<Hostel, Long> {
    boolean existsByCode(String code);
}
