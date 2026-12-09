package com.smartcampus.hostel.module.gym.service;

import com.smartcampus.hostel.common.BusinessException;
import com.smartcampus.hostel.common.ResourceNotFoundException;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.gym.dto.GymDtos.*;
import com.smartcampus.hostel.module.gym.entity.*;
import com.smartcampus.hostel.module.gym.repository.*;
import com.smartcampus.hostel.module.resident.entity.Resident;
import com.smartcampus.hostel.module.resident.repository.ResidentRepository;
import com.smartcampus.hostel.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GymService {

    private final GymAccessRuleRepository ruleRepository;
    private final GymAccessLogRepository logRepository;
    private final ExerciseRepository exerciseRepository;
    private final WorkoutProgramRepository programRepository;
    private final WorkoutSessionRepository sessionRepository;
    private final FitnessGoalRepository goalRepository;
    private final ResidentRepository residentRepository;
    private final AuditService auditService;

    public List<GymAccessRule> listRules() {
        return ruleRepository.findAllByOrderByStartTimeAsc();
    }

    @Transactional
    public GymAccessRule saveRule(Long id, GymAccessRuleRequest req, Long actorId) {
        if (!req.getEndTime().isAfter(req.getStartTime())) {
            throw new BusinessException("End time must be after start time");
        }
        GymAccessRule rule = id != null
                ? ruleRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Gym rule not found"))
                : new GymAccessRule();
        rule.setRuleName(req.getRuleName().trim());
        rule.setStartTime(req.getStartTime());
        rule.setEndTime(req.getEndTime());
        rule.setEndTimeExclusive(req.isEndTimeExclusive());
        rule.setEligibleYears(req.getEligibleYears().replaceAll("\\s+", ""));
        rule.setActive(req.isActive());
        rule.setDescription(req.getDescription());
        rule.setUpdatedBy(actorId);
        GymAccessRule saved = ruleRepository.save(rule);
        auditService.logSuccess("GYM", id != null ? "UPDATE_RULE" : "CREATE_RULE", "GymAccessRule", saved.getId(),
                "{\"years\":\"" + saved.getEligibleYears() + "\"}");
        return saved;
    }

    /**
     * Pure Decision Algorithm: CheckGymAccess(residentYear, currentTime)
     * Report Chapter 5 & Appendix C.
     */
    public GymAccessDecisionDto evaluateAccess(Resident resident, LocalTime timeToCheck) {
        LocalTime t = timeToCheck != null ? timeToCheck : LocalTime.now();
        List<GymAccessRule> activeRules = ruleRepository.findByActiveTrueOrderByStartTimeAsc();

        GymAccessRule matchedWindow = null;
        for (GymAccessRule rule : activeRules) {
            boolean afterStart = !t.isBefore(rule.getStartTime());
            boolean beforeEnd = rule.isEndTimeExclusive()
                    ? t.isBefore(rule.getEndTime())
                    : !t.isAfter(rule.getEndTime());
            if (afterStart && beforeEnd) {
                matchedWindow = rule;
                break;
            }
        }

        if (matchedWindow == null) {
            return GymAccessDecisionDto.builder()
                    .residentId(resident != null ? resident.getId() : null)
                    .residentCode(resident != null ? resident.getResidentCode() : null)
                    .residentName(resident != null ? resident.getFullName() : null)
                    .academicYear(resident != null ? resident.getAcademicYear() : 0)
                    .checkedTime(t)
                    .decision("NOT_ALLOWED")
                    .reason("Outside configured gym access windows")
                    .freeFacility(true)
                    .bookingRequired(false)
                    .build();
        }

        int year = resident.getAcademicYear();
        Set<Integer> allowedYears = Arrays.stream(matchedWindow.getEligibleYears().split(","))
                .filter(s -> !s.isBlank())
                .map(String::trim)
                .map(Integer::parseInt)
                .collect(Collectors.toSet());

        boolean allowed = allowedYears.contains(year);
        String reason = allowed
                ? "Eligible for " + matchedWindow.getRuleName() + " (Year " + year + ")"
                : "Year " + year + " resident is not eligible during " + matchedWindow.getRuleName()
                  + " (allowed years: " + matchedWindow.getEligibleYears() + ")";

        return GymAccessDecisionDto.builder()
                .residentId(resident.getId())
                .residentCode(resident.getResidentCode())
                .residentName(resident.getFullName())
                .academicYear(year)
                .checkedTime(t)
                .decision(allowed ? "ALLOWED" : "NOT_ALLOWED")
                .matchedRuleId(matchedWindow.getId())
                .matchedRuleName(matchedWindow.getRuleName())
                .reason(reason)
                .freeFacility(true)
                .bookingRequired(false)
                .build();
    }

    @Transactional
    public GymAccessDecisionDto checkAndLogAccess(GymAccessCheckRequest req, CustomUserDetails actor) {
        Resident resident;
        if (req != null && req.getResidentId() != null) {
            if (!actor.hasPermission("GYM:MANAGE_RULES") && !actor.hasRole("SECURITY_STAFF") && !actor.hasRole("SPORTS_GYM_STAFF")) {
                Resident self = residentRepository.findByUserId(actor.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
                if (!self.getId().equals(req.getResidentId())) {
                    throw new AccessDeniedException("Cannot check gym access for another resident");
                }
            }
            resident = residentRepository.findById(req.getResidentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resident not found"));
        } else {
            resident = residentRepository.findByUserId(actor.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resident profile not linked to user"));
        }

        LocalTime checkTime = (req != null && req.getCheckTime() != null) ? req.getCheckTime() : LocalTime.now();
        GymAccessDecisionDto decision = evaluateAccess(resident, checkTime);

        logRepository.save(GymAccessLog.builder()
                .resident(resident)
                .academicYear(resident.getAcademicYear())
                .checkedAt(Instant.now())
                .localTimeChecked(decision.getCheckedTime())
                .decision(decision.getDecision())
                .matchedRuleId(decision.getMatchedRuleId())
                .reason(decision.getReason())
                .checkedByUserId(actor.getId())
                .build());

        return decision;
    }

    public Page<GymAccessLogDto> listAccessLogs(Long residentId, CustomUserDetails actor, Pageable pageable) {
        if (actor.hasRole("RESIDENT") && !actor.hasPermission("GYM:MANAGE_RULES")) {
            Resident self = residentRepository.findByUserId(actor.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
            return logRepository.findByResidentIdOrderByCheckedAtDesc(self.getId(), pageable).map(this::toLogDto);
        }
        Page<GymAccessLog> page = residentId != null
                ? logRepository.findByResidentIdOrderByCheckedAtDesc(residentId, pageable)
                : logRepository.findAllByOrderByCheckedAtDesc(pageable);
        return page.map(this::toLogDto);
    }

    // EXERCISES & WORKOUT PROGRAMS
    public List<Exercise> listExercises(String category) {
        if (category != null && !category.isBlank()) {
            return exerciseRepository.findByCategoryOrderByNameAsc(category.toUpperCase());
        }
        return exerciseRepository.findAll();
    }

    public List<WorkoutProgram> listPrograms() {
        return programRepository.findAll();
    }

    // WORKOUT SESSIONS
    public List<WorkoutSession> listMySessions(Long userId) {
        Resident resident = residentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
        return sessionRepository.findByResidentIdOrderBySessionDateDescCreatedAtDesc(resident.getId());
    }

    @Transactional
    public WorkoutSession createWorkoutSession(Long userId, CreateWorkoutSessionRequest req) {
        Resident resident = residentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
        WorkoutProgram program = req.getProgramId() != null
                ? programRepository.findById(req.getProgramId()).orElse(null)
                : null;

        WorkoutSession session = WorkoutSession.builder()
                .resident(resident)
                .program(program)
                .sessionDate(req.getSessionDate() != null ? req.getSessionDate() : LocalDate.now())
                .title(req.getTitle().trim())
                .warmupNotes(req.getWarmupNotes())
                .cooldownNotes(req.getCooldownNotes())
                .durationMinutes(req.getDurationMinutes())
                .restSeconds(req.getRestSeconds())
                .status("IN_PROGRESS")
                .build();

        if (req.getExercises() != null) {
            int order = 1;
            for (WorkoutExerciseRequest exReq : req.getExercises()) {
                Exercise ex = exerciseRepository.findById(exReq.getExerciseId())
                        .orElseThrow(() -> new ResourceNotFoundException("Exercise not found: " + exReq.getExerciseId()));
                session.getExercises().add(WorkoutExercise.builder()
                        .workoutSession(session)
                        .exercise(ex)
                        .setsCount(exReq.getSetsCount())
                        .repsCount(exReq.getRepsCount())
                        .weightKg(exReq.getWeightKg() != null ? exReq.getWeightKg() : BigDecimal.ZERO)
                        .durationSeconds(exReq.getDurationSeconds())
                        .restSeconds(exReq.getRestSeconds())
                        .completed(exReq.isCompleted())
                        .notes(exReq.getNotes())
                        .sortOrder(order++)
                        .build());
            }
        }
        return sessionRepository.save(session);
    }

    @Transactional
    public WorkoutSession completeSession(Long sessionId, Long userId, Integer durationMinutes) {
        WorkoutSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Workout session not found"));
        if (session.getResident().getUser() == null || !session.getResident().getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Cannot complete another resident's workout session");
        }
        session.setStatus("COMPLETED");
        session.setCompletedAt(Instant.now());
        if (durationMinutes != null && durationMinutes > 0) {
            session.setDurationMinutes(durationMinutes);
        }
        session.getExercises().forEach(we -> we.setCompleted(true));
        WorkoutSession saved = sessionRepository.save(session);
        auditService.logSuccess("GYM", "COMPLETE_WORKOUT", "WorkoutSession", saved.getId(), "{}");
        return saved;
    }

    public WorkoutProgressSummaryDto getProgressSummary(Long userId) {
        Resident resident = residentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
        List<WorkoutSession> sessions = sessionRepository.findByResidentIdOrderBySessionDateDescCreatedAtDesc(resident.getId());
        List<WorkoutSession> completed = sessions.stream().filter(s -> "COMPLETED".equals(s.getStatus())).toList();

        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.minusDays(6);
        LocalDate monthStart = today.withDayOfMonth(1);

        int weeklyMinutes = completed.stream()
                .filter(s -> !s.getSessionDate().isBefore(weekStart))
                .mapToInt(WorkoutSession::getDurationMinutes).sum();
        int monthlySessions = (int) completed.stream()
                .filter(s -> !s.getSessionDate().isBefore(monthStart)).count();

        // Compute streak
        Set<LocalDate> activeDates = completed.stream().map(WorkoutSession::getSessionDate).collect(Collectors.toSet());
        int streak = 0;
        LocalDate cursor = activeDates.contains(today) ? today : today.minusDays(1);
        while (activeDates.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }

        // Personal records by exercise name
        Map<String, BigDecimal> prs = new LinkedHashMap<>();
        for (WorkoutSession s : completed) {
            for (WorkoutExercise we : s.getExercises()) {
                if (we.getWeightKg() != null && we.getWeightKg().compareTo(BigDecimal.ZERO) > 0) {
                    String name = we.getExercise().getName();
                    prs.merge(name, we.getWeightKg(), BigDecimal::max);
                }
            }
        }

        return WorkoutProgressSummaryDto.builder()
                .totalSessions(sessions.size())
                .completedSessions(completed.size())
                .currentStreakDays(streak)
                .weeklyMinutes(weeklyMinutes)
                .monthlySessions(monthlySessions)
                .personalRecordsKg(prs)
                .build();
    }

    public List<FitnessGoal> listGoals(Long userId) {
        Resident resident = residentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
        return goalRepository.findByResidentIdOrderByCreatedAtDesc(resident.getId());
    }

    @Transactional
    public FitnessGoal createGoal(Long userId, CreateFitnessGoalRequest req) {
        Resident resident = residentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
        return goalRepository.save(FitnessGoal.builder()
                .residentId(resident.getId())
                .goalType(req.getGoalType().trim())
                .targetValue(req.getTargetValue())
                .currentValue(req.getCurrentValue() != null ? req.getCurrentValue() : BigDecimal.ZERO)
                .unit(req.getUnit().trim())
                .targetDate(req.getTargetDate())
                .status("ACTIVE")
                .build());
    }

    @Transactional
    public FitnessGoal updateGoalProgress(Long goalId, BigDecimal currentValue, Long userId) {
        Resident resident = residentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
        FitnessGoal goal = goalRepository.findById(goalId)
                .orElseThrow(() -> new ResourceNotFoundException("Goal not found"));
        if (!goal.getResidentId().equals(resident.getId())) {
            throw new AccessDeniedException("Cannot update another resident's goal");
        }
        goal.setCurrentValue(currentValue);
        if (currentValue.compareTo(goal.getTargetValue()) >= 0) {
            goal.setStatus("ACHIEVED");
        }
        return goalRepository.save(goal);
    }

    private GymAccessLogDto toLogDto(GymAccessLog l) {
        return GymAccessLogDto.builder()
                .id(l.getId())
                .residentId(l.getResident().getId())
                .residentCode(l.getResident().getResidentCode())
                .residentName(l.getResident().getFullName())
                .academicYear(l.getAcademicYear())
                .checkedAt(l.getCheckedAt())
                .localTimeChecked(l.getLocalTimeChecked())
                .decision(l.getDecision())
                .matchedRuleId(l.getMatchedRuleId())
                .reason(l.getReason())
                .build();
    }
}
