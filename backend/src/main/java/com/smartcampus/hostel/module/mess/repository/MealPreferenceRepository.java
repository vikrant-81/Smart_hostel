package com.smartcampus.hostel.module.mess.repository;

import com.smartcampus.hostel.module.mess.entity.MealPreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MealPreferenceRepository extends JpaRepository<MealPreference, Long> {
    Optional<MealPreference> findByResidentId(Long residentId);
}
