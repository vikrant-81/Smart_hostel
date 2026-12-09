package com.smartcampus.hostel.module.gym.repository;

import com.smartcampus.hostel.module.gym.entity.FitnessGoal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FitnessGoalRepository extends JpaRepository<FitnessGoal, Long> {
    List<FitnessGoal> findByResidentIdOrderByCreatedAtDesc(Long residentId);
}
