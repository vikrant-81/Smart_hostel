package com.smartcampus.hostel.module.mess.repository;

import com.smartcampus.hostel.module.mess.entity.WastageRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface WastageRecordRepository extends JpaRepository<WastageRecord, Long> {
    List<WastageRecord> findByMealDateBetweenOrderByMealDateDesc(LocalDate start, LocalDate end);
    List<WastageRecord> findAllByOrderByMealDateDescRecordedAtDesc();
}
