package com.smartcampus.hostel.module.event.repository;

import com.smartcampus.hostel.module.event.entity.EventAttendance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventAttendanceRepository extends JpaRepository<EventAttendance, Long> {
    Optional<EventAttendance> findByEventIdAndResidentId(Long eventId, Long residentId);
    List<EventAttendance> findByEventId(Long eventId);
}
