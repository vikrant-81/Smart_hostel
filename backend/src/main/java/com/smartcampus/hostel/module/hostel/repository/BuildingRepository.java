package com.smartcampus.hostel.module.hostel.repository;

import com.smartcampus.hostel.module.hostel.entity.Building;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BuildingRepository extends JpaRepository<Building, Long> {
    List<Building> findByHostelIdOrderByCodeAsc(Long hostelId);
}
