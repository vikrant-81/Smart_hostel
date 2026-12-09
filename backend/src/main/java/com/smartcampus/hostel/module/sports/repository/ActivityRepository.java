package com.smartcampus.hostel.module.sports.repository;

import com.smartcampus.hostel.module.sports.entity.Activity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ActivityRepository extends JpaRepository<Activity, Long> {
    List<Activity> findAllByOrderByScheduledDateDescStartTimeAsc();
}
