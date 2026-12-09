package com.smartcampus.hostel.module.sports.repository;

import com.smartcampus.hostel.module.sports.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamRepository extends JpaRepository<Team, Long> {}
