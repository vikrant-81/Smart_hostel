package com.smartcampus.hostel.module.mess.repository;

import com.smartcampus.hostel.module.mess.entity.MealCount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MealCountRepository extends JpaRepository<MealCount, Long> {
    Optional<MealCount> findByMealId(Long mealId);
    List<MealCount> findByMealDateBetweenOrderByMealDateAsc(LocalDate start, LocalDate end);
}
