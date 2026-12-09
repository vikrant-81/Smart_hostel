package com.smartcampus.hostel.module.sports.repository;

import com.smartcampus.hostel.module.sports.entity.Participation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParticipationRepository extends JpaRepository<Participation, Long> {
    List<Participation> findByActivityId(Long activityId);
    List<Participation> findByResidentIdOrderByCreatedAtDesc(Long residentId);
}
