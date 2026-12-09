package com.smartcampus.hostel.module.event.repository;

import com.smartcampus.hostel.module.event.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findAllByOrderByEventDateDescStartTimeAsc();
}
