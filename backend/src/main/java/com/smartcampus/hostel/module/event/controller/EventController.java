package com.smartcampus.hostel.module.event.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.module.event.entity.EventAttendance;
import com.smartcampus.hostel.module.event.entity.EventRegistration;
import com.smartcampus.hostel.module.event.service.EventService;
import com.smartcampus.hostel.module.event.service.EventService.EventDto;
import com.smartcampus.hostel.security.CustomUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    @GetMapping("/api/events")
    @PreAuthorize("hasAnyAuthority('EVENT:MANAGE','EVENT:REGISTER')")
    public ApiResponse<List<EventDto>> listEvents(@AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(eventService.listEvents(user));
    }

    @PostMapping("/api/events")
    @PreAuthorize("hasAuthority('EVENT:MANAGE')")
    public ApiResponse<EventDto> createEvent(@Valid @RequestBody CreateEventReq req,
                                             @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Event created", eventService.createEvent(
                req.title, req.category, req.description, req.venue,
                req.eventDate, req.startTime, req.endTime, req.capacity,
                req.capacityPolicy, req.announcement, user.getId()));
    }

    @PostMapping("/api/registrations")
    @PreAuthorize("hasAnyAuthority('EVENT:REGISTER','EVENT:MANAGE')")
    public ApiResponse<EventRegistration> register(@Valid @RequestBody RegisterReq req,
                                                   @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Registration processed", eventService.register(req.eventId, req.residentId, user));
    }

    @GetMapping("/api/registrations")
    @PreAuthorize("hasAnyAuthority('EVENT:REGISTER','EVENT:MANAGE')")
    public ApiResponse<List<EventRegistration>> listRegistrations(
            @RequestParam(required = false) Long eventId,
            @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(eventService.listRegistrations(eventId, user));
    }

    @PostMapping("/api/registrations/{id}/cancel")
    @PreAuthorize("hasAnyAuthority('EVENT:REGISTER','EVENT:MANAGE')")
    public ApiResponse<EventRegistration> cancel(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Registration cancelled", eventService.cancelRegistration(id, user));
    }

    @PostMapping("/api/events/{eventId}/attendance")
    @PreAuthorize("hasAuthority('EVENT:MANAGE')")
    public ApiResponse<EventAttendance> markAttendance(@PathVariable Long eventId,
                                                       @Valid @RequestBody MarkEventAttReq req,
                                                       @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Attendance recorded", eventService.markAttendance(eventId, req.residentId, req.attended, user.getId()));
    }

    @GetMapping("/api/events/{eventId}/attendance")
    @PreAuthorize("hasAuthority('EVENT:MANAGE')")
    public ApiResponse<List<EventAttendance>> listAttendance(@PathVariable Long eventId) {
        return ApiResponse.ok(eventService.listAttendance(eventId));
    }

    @Data public static class CreateEventReq {
        @NotBlank String title; @NotBlank String category; @NotBlank String description; @NotBlank String venue;
        @NotNull LocalDate eventDate; @NotNull LocalTime startTime; @NotNull LocalTime endTime;
        @Min(1) int capacity = 50; String capacityPolicy; String announcement;
    }
    @Data public static class RegisterReq { @NotNull Long eventId; Long residentId; }
    @Data public static class MarkEventAttReq { @NotNull Long residentId; boolean attended = true; }
}
