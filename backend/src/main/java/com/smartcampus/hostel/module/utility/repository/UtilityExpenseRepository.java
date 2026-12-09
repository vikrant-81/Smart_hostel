package com.smartcampus.hostel.module.utility.repository;

import com.smartcampus.hostel.module.utility.entity.UtilityExpense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UtilityExpenseRepository extends JpaRepository<UtilityExpense, Long> {
    List<UtilityExpense> findAllByOrderByBillingMonthDescIdDesc();
}
