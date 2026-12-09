package com.smartcampus.hostel.module.event.repository;

import com.smartcampus.hostel.module.event.entity.EventRegistration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventRegistrationRepository extends JpaRepository<EventRegistration, Long> {
    Optional<EventRegistration> findByEventIdAndResidentId(Long eventId, Long residentId);
    List<EventRegistration> findByEventIdOrderByRegisteredAtAsc(Long eventId);
    List<EventRegistration> findByResidentIdOrderByRegisteredAtDesc(Long residentId);
    long countByEventIdAndStatus(Long eventId, String status);
}
