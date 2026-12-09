package com.smartcampus.hostel.module.gym.repository;

import com.smartcampus.hostel.module.gym.entity.GymAccessRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GymAccessRuleRepository extends JpaRepository<GymAccessRule, Long> {
    List<GymAccessRule> findByActiveTrueOrderByStartTimeAsc();
    List<GymAccessRule> findAllByOrderByStartTimeAsc();
}
