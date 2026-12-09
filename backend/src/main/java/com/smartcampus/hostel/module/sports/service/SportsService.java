package com.smartcampus.hostel.module.sports.service;

import com.smartcampus.hostel.common.BusinessException;
import com.smartcampus.hostel.common.ResourceNotFoundException;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.resident.entity.Resident;
import com.smartcampus.hostel.module.resident.repository.ResidentRepository;
import com.smartcampus.hostel.module.sports.entity.*;
import com.smartcampus.hostel.module.sports.repository.*;
import com.smartcampus.hostel.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SportsService {

    private final FacilityRepository facilityRepository;
    private final EquipmentRepository equipmentRepository;
    private final TeamRepository teamRepository;
    private final ActivityRepository activityRepository;
    private final ParticipationRepository participationRepository;
    private final ResidentRepository residentRepository;
    private final AuditService auditService;

    public List<Facility> listFacilities() { return facilityRepository.findAll(); }
    public List<Equipment> listEquipment() { return equipmentRepository.findAll(); }
    public List<Team> listTeams() { return teamRepository.findAll(); }
    public List<Activity> listActivities() { return activityRepository.findAllByOrderByScheduledDateDescStartTimeAsc(); }
    public List<Participation> listParticipations(Long activityId) { return participationRepository.findByActivityId(activityId); }

    @Transactional
    public Facility createFacility(String code, String name, String type, String location, int capacity) {
        return facilityRepository.save(Facility.builder()
                .code(code.trim().toUpperCase())
                .name(name.trim())
                .facilityType(type.toUpperCase())
                .location(location.trim())
                .capacity(capacity)
                .status("ACTIVE")
                .build());
    }

    @Transactional
    public Equipment createEquipment(String code, String name, Long facilityId, String category, int totalQty) {
        Facility fac = facilityId != null ? facilityRepository.findById(facilityId).orElse(null) : null;
        return equipmentRepository.save(Equipment.builder()
                .equipmentCode(code.trim().toUpperCase())
                .name(name.trim())
                .facility(fac)
                .category(category.trim())
                .totalQuantity(totalQty)
                .availableQuantity(totalQty)
                .conditionStatus("GOOD")
                .status("ACTIVE")
                .build());
    }

    @Transactional
    public Team createTeam(String name, String sportType, Long captainResidentId, String coachName) {
        return teamRepository.save(Team.builder()
                .name(name.trim())
                .sportType(sportType.trim())
                .captainResidentId(captainResidentId)
                .coachName(coachName)
                .build());
    }

    @Transactional
    public Activity createActivity(String title, String activityType, Long facilityId, Long teamId,
                                   LocalDate date, LocalTime startTime, LocalTime endTime, String description, Long userId) {
        Facility fac = facilityId != null ? facilityRepository.findById(facilityId).orElse(null) : null;
        Team team = teamId != null ? teamRepository.findById(teamId).orElse(null) : null;
        return activityRepository.save(Activity.builder()
                .title(title.trim())
                .activityType(activityType.toUpperCase())
                .facility(fac)
                .team(team)
                .scheduledDate(date)
                .startTime(startTime)
                .endTime(endTime)
                .description(description)
                .status("SCHEDULED")
                .createdBy(userId)
                .build());
    }

    @Transactional
    public Participation participate(Long activityId, Long residentId, Long equipmentId, int qty, String roleInActivity, CustomUserDetails actor) {
        Activity activity = activityRepository.findById(activityId)
                .orElseThrow(() -> new ResourceNotFoundException("Activity not found"));
        Resident resident = (residentId != null && actor.hasPermission("SPORTS:MANAGE"))
                ? residentRepository.findById(residentId).orElseThrow(() -> new ResourceNotFoundException("Resident not found"))
                : residentRepository.findByUserId(actor.getId()).orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));

        Equipment eq = null;
        if (equipmentId != null && qty > 0) {
            eq = equipmentRepository.findById(equipmentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Equipment not found"));
            if (eq.getAvailableQuantity() < qty) {
                throw new BusinessException("Insufficient available equipment quantity for " + eq.getName());
            }
            eq.setAvailableQuantity(eq.getAvailableQuantity() - qty);
            equipmentRepository.save(eq);
        }

        Participation p = participationRepository.save(Participation.builder()
                .activity(activity)
                .resident(resident)
                .team(activity.getTeam())
                .equipment(eq)
                .equipmentIssuedQty(qty)
                .equipmentReturned(qty == 0)
                .roleInActivity(roleInActivity)
                .attendanceStatus("REGISTERED")
                .build());
        auditService.logSuccess("SPORTS", "PARTICIPATE", "Participation", p.getId(),
                "{\"activityId\":" + activityId + ",\"equipmentQty\":" + qty + "}");
        return p;
    }

    @Transactional
    public Participation returnEquipment(Long participationId) {
        Participation p = participationRepository.findById(participationId)
                .orElseThrow(() -> new ResourceNotFoundException("Participation record not found"));
        if (p.isEquipmentReturned() || p.getEquipment() == null || p.getEquipmentIssuedQty() <= 0) {
            return p;
        }
        Equipment eq = p.getEquipment();
        eq.setAvailableQuantity(Math.min(eq.getTotalQuantity(), eq.getAvailableQuantity() + p.getEquipmentIssuedQty()));
        equipmentRepository.save(eq);
        p.setEquipmentReturned(true);
        return participationRepository.save(p);
    }
}
