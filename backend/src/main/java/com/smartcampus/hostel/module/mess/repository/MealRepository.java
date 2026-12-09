package com.smartcampus.hostel.module.mess.repository;

import com.smartcampus.hostel.module.mess.entity.Meal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface MealRepository extends JpaRepository<Meal, Long> {
    List<Meal> findByMenuIdOrderByStartTimeAsc(Long menuId);
    List<Meal> findByMealDateOrderByStartTimeAsc(LocalDate date);
    List<Meal> findByMealDateBetweenOrderByMealDateAscStartTimeAsc(LocalDate start, LocalDate end);
}
