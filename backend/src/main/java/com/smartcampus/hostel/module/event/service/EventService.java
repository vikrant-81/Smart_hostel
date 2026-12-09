package com.smartcampus.hostel.module.event.service;

import com.smartcampus.hostel.common.BusinessException;
import com.smartcampus.hostel.common.ResourceNotFoundException;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.event.entity.*;
import com.smartcampus.hostel.module.event.repository.*;
import com.smartcampus.hostel.module.notification.service.NotificationService;
import com.smartcampus.hostel.module.resident.entity.Resident;
import com.smartcampus.hostel.module.resident.repository.ResidentRepository;
import com.smartcampus.hostel.module.settings.service.SystemSettingService;
import com.smartcampus.hostel.security.CustomUserDetails;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final EventRegistrationRepository registrationRepository;
    private final EventAttendanceRepository attendanceRepository;
    private final ResidentRepository residentRepository;
    private final SystemSettingService settingService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public List<EventDto> listEvents(CustomUserDetails actor) {
        Long residentId = residentRepository.findByUserId(actor.getId()).map(Resident::getId).orElse(null);
        return eventRepository.findAllByOrderByEventDateDescStartTimeAsc().stream()
                .map(e -> toDto(e, residentId)).toList();
    }

    @Transactional
    public EventDto createEvent(String title, String category, String description, String venue,
                                LocalDate date, LocalTime start, LocalTime end, int capacity,
                                String capacityPolicy, String announcement, Long userId) {
        String policy = (capacityPolicy != null && !capacityPolicy.isBlank())
                ? capacityPolicy.toUpperCase()
                : settingService.getString("event.default_capacity_policy", "BLOCK");
        Event event = eventRepository.save(Event.builder()
                .title(title.trim())
                .category(category.trim())
                .description(description.trim())
                .venue(venue.trim())
                .eventDate(date)
                .startTime(start)
                .endTime(end)
                .capacity(capacity)
                .capacityPolicy(policy)
                .announcement(announcement)
                .status("UPCOMING")
                .createdBy(userId)
                .build());
        auditService.logSuccess("EVENT", "CREATE_EVENT", "Event", event.getId(), "{\"title\":\"" + event.getTitle() + "\"}");
        return toDto(event, null);
    }

    @Transactional
    public EventRegistration register(Long eventId, Long residentIdOpt, CustomUserDetails actor) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        if ("CANCELLED".equals(event.getStatus()) || "COMPLETED".equals(event.getStatus())) {
            throw new BusinessException("Cannot register for a " + event.getStatus().toLowerCase() + " event");
        }

        Resident resident = (residentIdOpt != null && actor.hasPermission("EVENT:MANAGE"))
                ? residentRepository.findById(residentIdOpt).orElseThrow(() -> new ResourceNotFoundException("Resident not found"))
                : residentRepository.findByUserId(actor.getId()).orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));

        var existing = registrationRepository.findByEventIdAndResidentId(eventId, resident.getId());
        if (existing.isPresent() && !"CANCELLED".equals(existing.get().getStatus())) {
            throw new BusinessException("Resident is already registered or waitlisted for this event", HttpStatus.CONFLICT);
        }

        long registeredCount = registrationRepository.countByEventIdAndStatus(eventId, "REGISTERED");
        String status;
        if (registeredCount >= event.getCapacity()) {
            if ("WAITLIST".equalsIgnoreCase(event.getCapacityPolicy())) {
                status = "WAITLISTED";
            } else {
                throw new BusinessException("Event has reached maximum capacity (" + event.getCapacity() + ")");
            }
        } else {
            status = "REGISTERED";
        }

        EventRegistration reg = existing.orElse(EventRegistration.builder().event(event).resident(resident).build());
        reg.setStatus(status);
        reg.setRegisteredAt(Instant.now());
        EventRegistration saved = registrationRepository.save(reg);

        if (resident.getUser() != null) {
            notificationService.sendToUser(resident.getUser().getId(),
                    "Event Registration: " + status,
                    "Your registration for '" + event.getTitle() + "' on " + event.getEventDate() + " is " + status + ".",
                    "EVENT", "Event", event.getId(), actor.getId());
        }
        return saved;
    }

    @Transactional
    public EventRegistration cancelRegistration(Long registrationId, CustomUserDetails actor) {
        EventRegistration reg = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Registration not found"));
        if (!actor.hasPermission("EVENT:MANAGE")) {
            if (reg.getResident().getUser() == null || !reg.getResident().getUser().getId().equals(actor.getId())) {
                throw new BusinessException("Cannot cancel another resident's registration", HttpStatus.FORBIDDEN);
            }
        }
        boolean wasRegistered = "REGISTERED".equals(reg.getStatus());
        reg.setStatus("CANCELLED");
        registrationRepository.save(reg);

        if (wasRegistered) {
            // Auto-promote earliest waitlisted resident if any
            registrationRepository.findByEventIdOrderByRegisteredAtAsc(reg.getEvent().getId()).stream()
                    .filter(r -> "WAITLISTED".equals(r.getStatus()))
                    .findFirst()
                    .ifPresent(next -> {
                        next.setStatus("REGISTERED");
                        registrationRepository.save(next);
                        if (next.getResident().getUser() != null) {
                            notificationService.sendToUser(next.getResident().getUser().getId(),
                                    "Promoted from Waitlist",
                                    "A spot opened up! You are now REGISTERED for " + reg.getEvent().getTitle(),
                                    "EVENT", "Event", reg.getEvent().getId(), actor.getId());
                        }
                    });
        }
        return reg;
    }

    public List<EventRegistration> listRegistrations(Long eventId, CustomUserDetails actor) {
        if (eventId != null) {
            return registrationRepository.findByEventIdOrderByRegisteredAtAsc(eventId);
        }
        Resident self = residentRepository.findByUserId(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
        return registrationRepository.findByResidentIdOrderByRegisteredAtDesc(self.getId());
    }

    @Transactional
    public EventAttendance markAttendance(Long eventId, Long residentId, boolean attended, Long staffId) {
        Event event = eventRepository.findById(eventId).orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        Resident resident = residentRepository.findById(residentId).orElseThrow(() -> new ResourceNotFoundException("Resident not found"));
        EventAttendance att = attendanceRepository.findByEventIdAndResidentId(eventId, residentId)
                .orElse(EventAttendance.builder().event(event).resident(resident).build());
        att.setAttended(attended);
        att.setMarkedBy(staffId);
        att.setMarkedAt(Instant.now());
        return attendanceRepository.save(att);
    }

    public List<EventAttendance> listAttendance(Long eventId) {
        return attendanceRepository.findByEventId(eventId);
    }

    private EventDto toDto(Event e, Long residentId) {
        long regCount = registrationRepository.countByEventIdAndStatus(e.getId(), "REGISTERED");
        long waitCount = registrationRepository.countByEventIdAndStatus(e.getId(), "WAITLISTED");
        String myStatus = residentId != null
                ? registrationRepository.findByEventIdAndResidentId(e.getId(), residentId).map(EventRegistration::getStatus).orElse(null)
                : null;
        return EventDto.builder()
                .id(e.getId())
                .title(e.getTitle())
                .category(e.getCategory())
                .description(e.getDescription())
                .venue(e.getVenue())
                .eventDate(e.getEventDate())
                .startTime(e.getStartTime())
                .endTime(e.getEndTime())
                .capacity(e.getCapacity())
                .capacityPolicy(e.getCapacityPolicy())
                .status(e.getStatus())
                .announcement(e.getAnnouncement())
                .registeredCount(regCount)
                .waitlistedCount(waitCount)
                .myRegistrationStatus(myStatus)
                .build();
    }

    @Data
    @Builder
    public static class EventDto {
        private Long id;
        private String title;
        private String category;
        private String description;
        private String venue;
        private LocalDate eventDate;
        private LocalTime startTime;
        private LocalTime endTime;
        private int capacity;
        private String capacityPolicy;
        private String status;
        private String announcement;
        private long registeredCount;
        private long waitlistedCount;
        private String myRegistrationStatus;
    }
}
