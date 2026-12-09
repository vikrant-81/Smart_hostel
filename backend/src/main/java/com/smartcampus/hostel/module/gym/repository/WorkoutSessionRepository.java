package com.smartcampus.hostel.module.gym.repository;

import com.smartcampus.hostel.module.gym.entity.WorkoutSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkoutSessionRepository extends JpaRepository<WorkoutSession, Long> {
    List<WorkoutSession> findByResidentIdOrderBySessionDateDescCreatedAtDesc(Long residentId);
    long countByStatus(String status);
}
