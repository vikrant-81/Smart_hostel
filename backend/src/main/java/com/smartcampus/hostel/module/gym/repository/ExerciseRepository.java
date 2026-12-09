package com.smartcampus.hostel.module.gym.repository;

import com.smartcampus.hostel.module.gym.entity.Exercise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExerciseRepository extends JpaRepository<Exercise, Long> {
    List<Exercise> findByCategoryOrderByNameAsc(String category);
    Optional<Exercise> findByName(String name);
}
