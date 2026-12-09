package com.smartcampus.hostel.module.gym.repository;

import com.smartcampus.hostel.module.gym.entity.GymAccessLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GymAccessLogRepository extends JpaRepository<GymAccessLog, Long> {
    Page<GymAccessLog> findByResidentIdOrderByCheckedAtDesc(Long residentId, Pageable pageable);
    Page<GymAccessLog> findAllByOrderByCheckedAtDesc(Pageable pageable);
    long countByDecision(String decision);
}
