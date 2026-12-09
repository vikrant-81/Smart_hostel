package com.smartcampus.hostel.module.gym.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.common.PageResponse;
import com.smartcampus.hostel.module.gym.dto.GymDtos.*;
import com.smartcampus.hostel.module.gym.entity.*;
import com.smartcampus.hostel.module.gym.service.GymService;
import com.smartcampus.hostel.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class GymController {

    private final GymService gymService;

    @GetMapping("/api/gym/rules")
    @PreAuthorize("hasAnyAuthority('GYM:CHECK','GYM:MANAGE_RULES')")
    public ApiResponse<List<GymAccessRule>> listRules() {
        return ApiResponse.ok(gymService.listRules());
    }

    @PostMapping("/api/gym/rules")
    @PreAuthorize("hasAuthority('GYM:MANAGE_RULES')")
    public ApiResponse<GymAccessRule> createRule(@Valid @RequestBody GymAccessRuleRequest req,
                                                 @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Gym access rule saved", gymService.saveRule(null, req, user.getId()));
    }

    @PutMapping("/api/gym/rules/{id}")
    @PreAuthorize("hasAuthority('GYM:MANAGE_RULES')")
    public ApiResponse<GymAccessRule> updateRule(@PathVariable Long id,
                                                 @Valid @RequestBody GymAccessRuleRequest req,
                                                 @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Gym access rule updated", gymService.saveRule(id, req, user.getId()));
    }

    @PostMapping("/api/gym/check-access")
    @PreAuthorize("hasAuthority('GYM:CHECK')")
    public ApiResponse<GymAccessDecisionDto> checkAccess(@RequestBody(required = false) GymAccessCheckRequest req,
                                                         @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(gymService.checkAndLogAccess(req, user));
    }

    @GetMapping("/api/gym/logs")
    @PreAuthorize("hasAnyAuthority('GYM:CHECK','GYM:MANAGE_RULES')")
    public ApiResponse<PageResponse<GymAccessLogDto>> listLogs(
            @RequestParam(required = false) Long residentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(PageResponse.from(
                gymService.listAccessLogs(residentId, user, PageRequest.of(page, size))));
    }

    @GetMapping("/api/workouts/exercises")
    @PreAuthorize("hasAuthority('WORKOUT:TRACK')")
    public ApiResponse<List<Exercise>> listExercises(@RequestParam(required = false) String category) {
        return ApiResponse.ok(gymService.listExercises(category));
    }

    @GetMapping("/api/workouts/programs")
    @PreAuthorize("hasAuthority('WORKOUT:TRACK')")
    public ApiResponse<List<WorkoutProgram>> listPrograms() {
        return ApiResponse.ok(gymService.listPrograms());
    }

    @GetMapping("/api/workouts/sessions")
    @PreAuthorize("hasAuthority('WORKOUT:TRACK')")
    public ApiResponse<List<WorkoutSession>> mySessions(@AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(gymService.listMySessions(user.getId()));
    }

    @PostMapping("/api/workouts/sessions")
    @PreAuthorize("hasAuthority('WORKOUT:TRACK')")
    public ApiResponse<WorkoutSession> createSession(@Valid @RequestBody CreateWorkoutSessionRequest req,
                                                     @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Workout session created", gymService.createWorkoutSession(user.getId(), req));
    }

    @PostMapping("/api/workouts/sessions/{id}/complete")
    @PreAuthorize("hasAuthority('WORKOUT:TRACK')")
    public ApiResponse<WorkoutSession> completeSession(@PathVariable Long id,
                                                       @RequestBody(required = false) Map<String, Integer> body,
                                                       @AuthenticationPrincipal CustomUserDetails user) {
        Integer mins = body != null ? body.get("durationMinutes") : null;
        return ApiResponse.ok("Workout completed", gymService.completeSession(id, user.getId(), mins));
    }

    @GetMapping("/api/workouts/progress")
    @PreAuthorize("hasAuthority('WORKOUT:TRACK')")
    public ApiResponse<WorkoutProgressSummaryDto> progress(@AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(gymService.getProgressSummary(user.getId()));
    }

    @GetMapping("/api/workouts/goals")
    @PreAuthorize("hasAuthority('WORKOUT:TRACK')")
    public ApiResponse<List<FitnessGoal>> listGoals(@AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(gymService.listGoals(user.getId()));
    }

    @PostMapping("/api/workouts/goals")
    @PreAuthorize("hasAuthority('WORKOUT:TRACK')")
    public ApiResponse<FitnessGoal> createGoal(@Valid @RequestBody CreateFitnessGoalRequest req,
                                               @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Fitness goal created", gymService.createGoal(user.getId(), req));
    }

    @PatchMapping("/api/workouts/goals/{id}")
    @PreAuthorize("hasAuthority('WORKOUT:TRACK')")
    public ApiResponse<FitnessGoal> updateGoal(@PathVariable Long id,
                                               @RequestBody Map<String, BigDecimal> body,
                                               @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Goal updated", gymService.updateGoalProgress(id, body.get("currentValue"), user.getId()));
    }
}
