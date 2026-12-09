package com.smartcampus.hostel.module.sports.repository;

import com.smartcampus.hostel.module.sports.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FacilityRepository extends JpaRepository<Facility, Long> {}
