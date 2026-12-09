package com.smartcampus.hostel.module.mess.repository;

import com.smartcampus.hostel.module.mess.entity.MealSelection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MealSelectionRepository extends JpaRepository<MealSelection, Long> {
    Optional<MealSelection> findByMealIdAndResidentId(Long mealId, Long residentId);
    List<MealSelection> findByResidentIdOrderByMealDateDesc(Long residentId);
    List<MealSelection> findByMealDateOrderByMealTypeAsc(LocalDate date);
    long countByMealIdAndStatusIn(Long mealId, List<String> statuses);
    long countByMealDateAndMealTypeAndStatusIn(LocalDate date, String mealType, List<String> statuses);
}
