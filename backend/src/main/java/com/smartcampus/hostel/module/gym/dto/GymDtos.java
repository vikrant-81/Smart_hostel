package com.smartcampus.hostel.module.gym.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

public class GymDtos {

    @Data
    public static class GymAccessCheckRequest {
        private Long residentId; // optional if resident checks own
        private LocalTime checkTime; // optional; defaults to LocalTime.now()
    }

    @Data
    @Builder
    public static class GymAccessDecisionDto {
        private Long residentId;
        private String residentCode;
        private String residentName;
        private int academicYear;
        private LocalTime checkedTime;
        private String decision; // ALLOWED or NOT_ALLOWED
        private Long matchedRuleId;
        private String matchedRuleName;
        private String reason;
        private boolean freeFacility;
        private boolean bookingRequired;
    }

    @Data
    public static class GymAccessRuleRequest {
        @NotBlank private String ruleName;
        @NotNull private LocalTime startTime;
        @NotNull private LocalTime endTime;
        private boolean endTimeExclusive = true;
        @NotBlank private String eligibleYears; // e.g. "1,2,3,4"
        private boolean active = true;
        private String description;
    }

    @Data
    public static class WorkoutExerciseRequest {
        @NotNull private Long exerciseId;
        @Min(1) private int setsCount;
        @Min(1) private int repsCount;
        private BigDecimal weightKg = BigDecimal.ZERO;
        private int durationSeconds = 0;
        private int restSeconds = 60;
        private boolean completed = false;
        private String notes;
    }

    @Data
    public static class CreateWorkoutSessionRequest {
        private Long programId;
        private LocalDate sessionDate;
        @NotBlank private String title;
        private String warmupNotes;
        private String cooldownNotes;
        private int durationMinutes = 45;
        private int restSeconds = 60;
        private List<WorkoutExerciseRequest> exercises;
    }

    @Data
    public static class CreateFitnessGoalRequest {
        @NotBlank private String goalType;
        @NotNull private BigDecimal targetValue;
        private BigDecimal currentValue = BigDecimal.ZERO;
        @NotBlank private String unit;
        private LocalDate targetDate;
    }

    @Data
    @Builder
    public static class GymAccessLogDto {
        private Long id;
        private Long residentId;
        private String residentCode;
        private String residentName;
        private int academicYear;
        private Instant checkedAt;
        private LocalTime localTimeChecked;
        private String decision;
        private Long matchedRuleId;
        private String reason;
    }

    @Data
    @Builder
    public static class WorkoutProgressSummaryDto {
        private long totalSessions;
        private long completedSessions;
        private int currentStreakDays;
        private int weeklyMinutes;
        private int monthlySessions;
        private Map<String, BigDecimal> personalRecordsKg;
    }
}
