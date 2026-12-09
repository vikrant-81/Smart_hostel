package com.smartcampus.hostel.module.sports.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.module.sports.entity.*;
import com.smartcampus.hostel.module.sports.service.SportsService;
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
@RequestMapping("/api/sports")
@RequiredArgsConstructor
public class SportsController {

    private final SportsService sportsService;

    @GetMapping("/facilities")
    @PreAuthorize("hasAnyAuthority('SPORTS:MANAGE','SPORTS:PARTICIPATE')")
    public ApiResponse<List<Facility>> facilities() { return ApiResponse.ok(sportsService.listFacilities()); }

    @PostMapping("/facilities")
    @PreAuthorize("hasAuthority('SPORTS:MANAGE')")
    public ApiResponse<Facility> createFacility(@Valid @RequestBody FacilityReq req) {
        return ApiResponse.ok("Facility created", sportsService.createFacility(req.code, req.name, req.facilityType, req.location, req.capacity));
    }

    @GetMapping("/equipment")
    @PreAuthorize("hasAnyAuthority('SPORTS:MANAGE','SPORTS:PARTICIPATE')")
    public ApiResponse<List<Equipment>> equipment() { return ApiResponse.ok(sportsService.listEquipment()); }

    @PostMapping("/equipment")
    @PreAuthorize("hasAuthority('SPORTS:MANAGE')")
    public ApiResponse<Equipment> createEquipment(@Valid @RequestBody EquipmentReq req) {
        return ApiResponse.ok("Equipment created", sportsService.createEquipment(req.equipmentCode, req.name, req.facilityId, req.category, req.totalQuantity));
    }

    @GetMapping("/teams")
    @PreAuthorize("hasAnyAuthority('SPORTS:MANAGE','SPORTS:PARTICIPATE')")
    public ApiResponse<List<Team>> teams() { return ApiResponse.ok(sportsService.listTeams()); }

    @PostMapping("/teams")
    @PreAuthorize("hasAuthority('SPORTS:MANAGE')")
    public ApiResponse<Team> createTeam(@Valid @RequestBody TeamReq req) {
        return ApiResponse.ok("Team created", sportsService.createTeam(req.name, req.sportType, req.captainResidentId, req.coachName));
    }

    @GetMapping("/activities")
    @PreAuthorize("hasAnyAuthority('SPORTS:MANAGE','SPORTS:PARTICIPATE')")
    public ApiResponse<List<Activity>> activities() { return ApiResponse.ok(sportsService.listActivities()); }

    @PostMapping("/activities")
    @PreAuthorize("hasAuthority('SPORTS:MANAGE')")
    public ApiResponse<Activity> createActivity(@Valid @RequestBody ActivityReq req, @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Activity scheduled", sportsService.createActivity(
                req.title, req.activityType, req.facilityId, req.teamId, req.scheduledDate, req.startTime, req.endTime, req.description, user.getId()));
    }

    @GetMapping("/activities/{id}/participations")
    @PreAuthorize("hasAnyAuthority('SPORTS:MANAGE','SPORTS:PARTICIPATE')")
    public ApiResponse<List<Participation>> participations(@PathVariable Long id) {
        return ApiResponse.ok(sportsService.listParticipations(id));
    }

    @PostMapping("/activities/{id}/participate")
    @PreAuthorize("hasAnyAuthority('SPORTS:MANAGE','SPORTS:PARTICIPATE')")
    public ApiResponse<Participation> participate(@PathVariable Long id,
                                                  @RequestBody(required = false) ParticipateReq req,
                                                  @AuthenticationPrincipal CustomUserDetails user) {
        ParticipateReq r = req != null ? req : new ParticipateReq();
        return ApiResponse.ok("Participation recorded", sportsService.participate(id, r.residentId, r.equipmentId, r.equipmentIssuedQty, r.roleInActivity, user));
    }

    @PostMapping("/participations/{id}/return-equipment")
    @PreAuthorize("hasAuthority('SPORTS:MANAGE')")
    public ApiResponse<Participation> returnEq(@PathVariable Long id) {
        return ApiResponse.ok("Equipment returned", sportsService.returnEquipment(id));
    }

    @Data public static class FacilityReq { @NotBlank String code; @NotBlank String name; @NotBlank String facilityType; @NotBlank String location; @Min(1) int capacity = 20; }
    @Data public static class EquipmentReq { @NotBlank String equipmentCode; @NotBlank String name; Long facilityId; @NotBlank String category; @Min(1) int totalQuantity = 1; }
    @Data public static class TeamReq { @NotBlank String name; @NotBlank String sportType; Long captainResidentId; String coachName; }
    @Data public static class ActivityReq { @NotBlank String title; @NotBlank String activityType; Long facilityId; Long teamId; @NotNull LocalDate scheduledDate; @NotNull LocalTime startTime; @NotNull LocalTime endTime; String description; }
    @Data public static class ParticipateReq { Long residentId; Long equipmentId; int equipmentIssuedQty = 0; String roleInActivity; }
}
