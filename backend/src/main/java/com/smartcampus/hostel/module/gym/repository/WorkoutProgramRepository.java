package com.smartcampus.hostel.module.gym.repository;

import com.smartcampus.hostel.module.gym.entity.WorkoutProgram;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkoutProgramRepository extends JpaRepository<WorkoutProgram, Long> {
}
