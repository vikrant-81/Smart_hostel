package com.smartcampus.hostel.module.report.service;

import com.smartcampus.hostel.module.asset.repository.AssetRepository;
import com.smartcampus.hostel.module.complaint.entity.Complaint;
import com.smartcampus.hostel.module.complaint.repository.ComplaintRepository;
import com.smartcampus.hostel.module.event.repository.EventRepository;
import com.smartcampus.hostel.module.finance.entity.FeeRecord;
import com.smartcampus.hostel.module.finance.repository.FeeRecordRepository;
import com.smartcampus.hostel.module.gym.repository.GymAccessLogRepository;
import com.smartcampus.hostel.module.gym.repository.WorkoutSessionRepository;
import com.smartcampus.hostel.module.gym.service.GymService;
import com.smartcampus.hostel.module.hostel.dto.HostelDtos.HostelSummaryDto;
import com.smartcampus.hostel.module.hostel.repository.*;
import com.smartcampus.hostel.module.hostel.service.HostelService;
import com.smartcampus.hostel.module.maintenance.repository.WorkOrderRepository;
import com.smartcampus.hostel.module.medical.repository.MedicineRepository;
import com.smartcampus.hostel.module.mess.entity.MealCount;
import com.smartcampus.hostel.module.mess.entity.WastageRecord;
import com.smartcampus.hostel.module.mess.repository.*;
import com.smartcampus.hostel.module.mess.service.MessService;
import com.smartcampus.hostel.module.notification.service.NotificationService;
import com.smartcampus.hostel.module.resident.entity.Resident;
import com.smartcampus.hostel.module.resident.repository.*;
import com.smartcampus.hostel.module.resident.service.ResidentService;
import com.smartcampus.hostel.module.settings.service.SystemSettingService;
import com.smartcampus.hostel.module.utility.entity.UtilityReading;
import com.smartcampus.hostel.module.utility.repository.UtilityReadingRepository;
import com.smartcampus.hostel.security.CustomUserDetails;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ResidentRepository residentRepository;
    private final BedRepository bedRepository;
    private final RoomAllocationRepository allocationRepository;
    private final HostelService hostelService;
    private final ComplaintRepository complaintRepository;
    private final WorkOrderRepository workOrderRepository;
    private final LeaveRequestRepository leaveRepository;
    private final OutpassRepository outpassRepository;
    private final AttendanceRepository attendanceRepository;
    private final MealCountRepository mealCountRepository;
    private final WastageRecordRepository wastageRepository;
    private final MedicineRepository medicineRepository;
    private final GymAccessLogRepository gymLogRepository;
    private final WorkoutSessionRepository workoutSessionRepository;
    private final UtilityReadingRepository utilityReadingRepository;
    private final FeeRecordRepository feeRecordRepository;
    private final AssetRepository assetRepository;
    private final EventRepository eventRepository;
    private final SystemSettingService settingService;
    private final ResidentService residentService;
    private final MessService messService;
    private final GymService gymService;
    private final NotificationService notificationService;

    public AdminDashboardDto getAdminDashboard(LocalDate startDate, LocalDate endDate, CustomUserDetails actor) {
        LocalDate from = startDate != null ? startDate : LocalDate.now().minusDays(30);
        LocalDate to = endDate != null ? endDate : LocalDate.now();

        long totalResidents = residentRepository.count();
        long totalBeds = bedRepository.count();
        long occupiedBeds = allocationRepository.countByStatus("ACTIVE");
        long availableBeds = bedRepository.countByStatus("AVAILABLE");
        double occupancyPct = totalBeds > 0 ? Math.round((occupiedBeds * 1000.0) / totalBeds) / 10.0 : 0.0;

        List<HostelSummaryDto> hostelOccupancy = hostelService.listHostels();
        long openComplaints = complaintRepository.countByStatusIn(List.of("OPEN", "ASSIGNED", "IN_PROGRESS", "REOPENED"));

        // Average complaint resolution hours from real resolved records
        List<Complaint> resolved = complaintRepository.findAll().stream()
                .filter(c -> c.getResolvedAt() != null && c.getCreatedAt() != null)
                .toList();
        double avgResHours = resolved.isEmpty() ? 0.0 :
                Math.round(resolved.stream()
                        .mapToDouble(c -> Duration.between(c.getCreatedAt(), c.getResolvedAt()).toMinutes() / 60.0)
                        .average().orElse(0.0) * 10.0) / 10.0;

        List<MealCount> mealCounts = mealCountRepository.findByMealDateBetweenOrderByMealDateAsc(from, to);
        int totalMealsSelected = mealCounts.stream().mapToInt(MealCount::getSelectedCount).sum();
        List<WastageRecord> wastages = wastageRepository.findByMealDateBetweenOrderByMealDateDesc(from, to);
        BigDecimal totalWastageKg = wastages.stream().map(WastageRecord::getWastageKg).reduce(BigDecimal.ZERO, BigDecimal::add);

        // Utility trends grouped by billing month
        Map<String, UtilityMonthPoint> utilMap = new TreeMap<>();
        for (UtilityReading r : utilityReadingRepository.findAll()) {
            UtilityMonthPoint pt = utilMap.computeIfAbsent(r.getBillingMonth(), k -> new UtilityMonthPoint(k, BigDecimal.ZERO, BigDecimal.ZERO));
            if ("ELECTRICITY".equals(r.getMeter().getUtilityType())) {
                pt.electricityKwh = pt.electricityKwh.add(r.getConsumption());
            } else {
                pt.waterKl = pt.waterKl.add(r.getConsumption());
            }
        }

        BigDecimal feesCollected = BigDecimal.ZERO;
        BigDecimal feesPending = BigDecimal.ZERO;
        if (actor.hasPermission("FINANCE:VIEW_SUMMARY") || actor.hasPermission("FINANCE:MANAGE")) {
            BigDecimal billed = feeRecordRepository.sumTotalBilled();
            feesCollected = feeRecordRepository.sumTotalCollected();
            feesPending = billed.subtract(feesCollected);
        }

        long lowStockAlerts = 0;
        long expiringSoonAlerts = 0;
        if (actor.hasPermission("MEDICAL:MANAGE") || actor.hasRole("SUPER_ADMIN")) {
            lowStockAlerts = medicineRepository.findLowStockMedicines().size();
            int expDays = settingService.getInt("medical.expiry_alert_days", 30);
            expiringSoonAlerts = medicineRepository.findExpiringSoon(LocalDate.now().plusDays(expDays)).size();
        }

        return AdminDashboardDto.builder()
                .fromDate(from)
                .toDate(to)
                .totalResidents(totalResidents)
                .totalBeds(totalBeds)
                .occupiedBeds(occupiedBeds)
                .availableBeds(availableBeds)
                .occupancyPercentage(occupancyPct)
                .hostelOccupancy(hostelOccupancy)
                .openComplaints(openComplaints)
                .avgComplaintResolutionHours(avgResHours)
                .pendingLeaves(leaveRepository.countByStatus("SUBMITTED") + leaveRepository.countByStatus("UNDER_REVIEW"))
                .pendingOutpasses(outpassRepository.countByStatus("PENDING_APPROVAL"))
                .openWorkOrders(workOrderRepository.countByStatusIn(List.of("OPEN", "ASSIGNED", "IN_PROGRESS")))
                .totalMealsSelected(totalMealsSelected)
                .totalFoodWastageKg(totalWastageKg)
                .utilityTrends(new ArrayList<>(utilMap.values()))
                .mealDemandSeries(mealCounts.stream().map(mc -> new MealDemandPoint(
                        mc.getMealDate().toString() + " " + mc.getMealType(),
                        mc.getSelectedCount(), mc.getPreparedQuantity(), mc.getServedQuantity())).toList())
                .wastageSeries(wastages.stream().limit(12).map(w -> new WastagePoint(
                        w.getMealDate().toString() + " " + w.getMealType(),
                        w.getPreparedKg(), w.getWastageKg())).toList())
                .feesCollected(feesCollected)
                .feesPending(feesPending)
                .medicineLowStockAlerts(lowStockAlerts)
                .medicineExpiringSoonAlerts(expiringSoonAlerts)
                .gymAllowedEntries(gymLogRepository.countByDecision("ALLOWED"))
                .gymDeniedEntries(gymLogRepository.countByDecision("NOT_ALLOWED"))
                .completedWorkouts(workoutSessionRepository.countByStatus("COMPLETED"))
                .totalAssets(assetRepository.count())
                .utilityAnomaliesPending(utilityReadingRepository.countByAnomalyFlaggedTrueAndAnomalyReviewedFalse())
                .upcomingEvents(eventRepository.count())
                .build();
    }

    public ResidentDashboardDto getResidentDashboard(CustomUserDetails actor) {
        Resident resident = residentService.requireResidentByUserId(actor.getId());
        var profile = residentService.toResidentDto(resident);
        var todaysMeals = messService.getMealsByDate(LocalDate.now(), actor);
        var gymDecision = gymService.evaluateAccess(resident, LocalTime.now());
        var workoutProgress = gymService.getProgressSummary(actor.getId());
        var myFees = feeRecordRepository.findByResidentIdOrderByDueDateDesc(resident.getId(), PageRequest.of(0, 50)).getContent();
        BigDecimal totalPendingFees = myFees.stream()
                .filter(f -> !"PAID".equals(f.getStatus()) && !"WAIVED".equals(f.getStatus()))
                .map(f -> f.getAmount().subtract(f.getPaidAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return ResidentDashboardDto.builder()
                .profile(profile)
                .todaysMeals(todaysMeals)
                .gymAccessNow(gymDecision)
                .workoutProgress(workoutProgress)
                .pendingFeesAmount(totalPendingFees)
                .unreadNotifications(notificationService.unreadCount(actor.getId()))
                .recentAttendance(residentService.getResidentAttendance(resident.getId(), PageRequest.of(0, 7)).getContent())
                .openComplaintsCount(complaintRepository.findByResidentIdOrderByCreatedAtDesc(resident.getId(), PageRequest.of(0, 50))
                        .getContent().stream().filter(c -> !List.of("RESOLVED", "CLOSED").contains(c.getStatus())).count())
                .activeLeavesCount(leaveRepository.findByResidentIdOrderByCreatedAtDesc(resident.getId(), PageRequest.of(0, 50))
                        .getContent().stream().filter(l -> List.of("SUBMITTED", "UNDER_REVIEW", "APPROVED").contains(l.getStatus())).count())
                .build();
    }

    @Data @Builder
    public static class AdminDashboardDto {
        private LocalDate fromDate;
        private LocalDate toDate;
        private long totalResidents;
        private long totalBeds;
        private long occupiedBeds;
        private long availableBeds;
        private double occupancyPercentage;
        private List<HostelSummaryDto> hostelOccupancy;
        private long openComplaints;
        private double avgComplaintResolutionHours;
        private long pendingLeaves;
        private long pendingOutpasses;
        private long openWorkOrders;
        private int totalMealsSelected;
        private BigDecimal totalFoodWastageKg;
        private List<UtilityMonthPoint> utilityTrends;
        private List<MealDemandPoint> mealDemandSeries;
        private List<WastagePoint> wastageSeries;
        private BigDecimal feesCollected;
        private BigDecimal feesPending;
        private long medicineLowStockAlerts;
        private long medicineExpiringSoonAlerts;
        private long gymAllowedEntries;
        private long gymDeniedEntries;
        private long completedWorkouts;
        private long totalAssets;
        private long utilityAnomaliesPending;
        private long upcomingEvents;
    }

    @Data
    public static class UtilityMonthPoint {
        private final String billingMonth;
        private BigDecimal electricityKwh;
        private BigDecimal waterKl;
        public UtilityMonthPoint(String m, BigDecimal e, BigDecimal w) { this.billingMonth = m; this.electricityKwh = e; this.waterKl = w; }
    }

    @Data
    public static class MealDemandPoint {
        private final String label;
        private final int selected;
        private final int prepared;
        private final int served;
    }

    @Data
    public static class WastagePoint {
        private final String label;
        private final BigDecimal preparedKg;
        private final BigDecimal wastageKg;
    }

    @Data @Builder
    public static class ResidentDashboardDto {
        private Object profile;
        private Object todaysMeals;
        private Object gymAccessNow;
        private Object workoutProgress;
        private BigDecimal pendingFeesAmount;
        private long unreadNotifications;
        private Object recentAttendance;
        private long openComplaintsCount;
        private long activeLeavesCount;
    }
}
