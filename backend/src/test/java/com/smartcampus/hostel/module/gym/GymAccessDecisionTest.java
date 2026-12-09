package com.smartcampus.hostel.module.gym;

import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.gym.dto.GymDtos.GymAccessDecisionDto;
import com.smartcampus.hostel.module.gym.entity.GymAccessRule;
import com.smartcampus.hostel.module.gym.repository.*;
import com.smartcampus.hostel.module.gym.service.GymService;
import com.smartcampus.hostel.module.resident.entity.Resident;
import com.smartcampus.hostel.module.resident.repository.ResidentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GymAccessDecisionTest {

    @Mock private GymAccessRuleRepository ruleRepository;
    @Mock private GymAccessLogRepository logRepository;
    @Mock private ExerciseRepository exerciseRepository;
    @Mock private WorkoutProgramRepository programRepository;
    @Mock private WorkoutSessionRepository sessionRepository;
    @Mock private FitnessGoalRepository goalRepository;
    @Mock private ResidentRepository residentRepository;
    @Mock private AuditService auditService;

    private GymService gymService;

    @BeforeEach
    void setUp() {
        gymService = new GymService(ruleRepository, logRepository, exerciseRepository, programRepository,
                sessionRepository, goalRepository, residentRepository, auditService);

        GymAccessRule morning = GymAccessRule.builder()
                .id(1L).ruleName("Morning Access (All Years)")
                .startTime(LocalTime.of(6, 0)).endTime(LocalTime.of(8, 0))
                .endTimeExclusive(true).eligibleYears("1,2,3,4").active(true).build();
        GymAccessRule evening = GymAccessRule.builder()
                .id(2L).ruleName("Evening Access (Senior Years)")
                .startTime(LocalTime.of(17, 0)).endTime(LocalTime.of(20, 0))
                .endTimeExclusive(true).eligibleYears("2,3,4").active(true).build();

        when(ruleRepository.findByActiveTrueOrderByStartTimeAsc()).thenReturn(List.of(morning, evening));
    }

    private Resident residentYear(int year) {
        return Resident.builder().id((long) year).residentCode("RES-Y" + year)
                .firstName("Student").lastName("Year" + year).academicYear(year).build();
    }

    @Test
    @DisplayName("TC-13 & Boundary: All 4 years ALLOWED in Morning 06:00-08:00 (start inclusive, end exclusive)")
    void morningSlotAllYears() {
        for (int year = 1; year <= 4; year++) {
            GymAccessDecisionDto atStart = gymService.evaluateAccess(residentYear(year), LocalTime.of(6, 0));
            GymAccessDecisionDto mid = gymService.evaluateAccess(residentYear(year), LocalTime.of(7, 15));
            GymAccessDecisionDto atEnd = gymService.evaluateAccess(residentYear(year), LocalTime.of(8, 0));

            assertThat(atStart.getDecision()).isEqualTo("ALLOWED");
            assertThat(mid.getDecision()).isEqualTo("ALLOWED");
            assertThat(atEnd.getDecision()).isEqualTo("NOT_ALLOWED");
            assertThat(atStart.isFreeFacility()).isTrue();
            assertThat(atStart.isBookingRequired()).isFalse();
        }
    }

    @Test
    @DisplayName("TC-14 & TC-15: Evening 17:00-20:00 denies Year 1, allows Years 2, 3, 4")
    void eveningSlotYearPolicy() {
        GymAccessDecisionDto y1 = gymService.evaluateAccess(residentYear(1), LocalTime.of(18, 0));
        assertThat(y1.getDecision()).isEqualTo("NOT_ALLOWED");

        for (int year = 2; year <= 4; year++) {
            GymAccessDecisionDto start = gymService.evaluateAccess(residentYear(year), LocalTime.of(17, 0));
            GymAccessDecisionDto mid = gymService.evaluateAccess(residentYear(year), LocalTime.of(19, 30));
            GymAccessDecisionDto end = gymService.evaluateAccess(residentYear(year), LocalTime.of(20, 0));

            assertThat(start.getDecision()).isEqualTo("ALLOWED");
            assertThat(mid.getDecision()).isEqualTo("ALLOWED");
            assertThat(end.getDecision()).isEqualTo("NOT_ALLOWED");
        }
    }

    @Test
    @DisplayName("TC-16: Outside configured windows returns NOT_ALLOWED for all years")
    void outsideWindowsDenied() {
        for (int year = 1; year <= 4; year++) {
            assertThat(gymService.evaluateAccess(residentYear(year), LocalTime.of(5, 59)).getDecision()).isEqualTo("NOT_ALLOWED");
            assertThat(gymService.evaluateAccess(residentYear(year), LocalTime.of(12, 0)).getDecision()).isEqualTo("NOT_ALLOWED");
            assertThat(gymService.evaluateAccess(residentYear(year), LocalTime.of(21, 0)).getDecision()).isEqualTo("NOT_ALLOWED");
        }
    }
}
