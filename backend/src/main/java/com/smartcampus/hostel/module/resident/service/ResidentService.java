package com.smartcampus.hostel.module.resident.service;

import com.smartcampus.hostel.common.BusinessException;
import com.smartcampus.hostel.common.ResourceNotFoundException;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.auth.entity.Role;
import com.smartcampus.hostel.module.auth.entity.User;
import com.smartcampus.hostel.module.auth.repository.RoleRepository;
import com.smartcampus.hostel.module.auth.repository.UserRepository;
import com.smartcampus.hostel.module.hostel.entity.RoomAllocation;
import com.smartcampus.hostel.module.hostel.repository.RoomAllocationRepository;
import com.smartcampus.hostel.module.notification.service.NotificationService;
import com.smartcampus.hostel.module.resident.dto.ResidentDtos.*;
import com.smartcampus.hostel.module.resident.entity.*;
import com.smartcampus.hostel.module.resident.repository.*;
import com.smartcampus.hostel.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ResidentService {

    private final ResidentRepository residentRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final OutpassRepository outpassRepository;
    private final RoomAllocationRepository allocationRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public Resident requireResidentByUserId(Long userId) {
        return residentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resident profile not linked to current user"));
    }

    public Page<ResidentDto> searchResidents(String q, Long hostelId, Integer year, Pageable pageable) {
        return residentRepository.searchResidents(
                (q == null || q.isBlank()) ? null : q.trim(), hostelId, year, pageable
        ).map(this::toResidentDto);
    }

    public ResidentDto getResident(Long id, CustomUserDetails actor) {
        Resident r = residentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resident not found"));
        if (!actor.hasPermission("RESIDENT:VIEW") && !actor.hasPermission("RESIDENT:MANAGE")) {
            if (r.getUser() == null || !r.getUser().getId().equals(actor.getId())) {
                throw new AccessDeniedException("Cannot view another resident's profile");
            }
        }
        return toResidentDto(r);
    }

    public ResidentDto getMyProfile(Long userId) {
        return toResidentDto(requireResidentByUserId(userId));
    }

    @Transactional
    public ResidentDto createResident(CreateResidentRequest req) {
        if (residentRepository.existsByResidentCode(req.getResidentCode())) {
            throw new BusinessException("Resident code already exists", HttpStatus.CONFLICT);
        }
        if (residentRepository.existsByEmail(req.getEmail())) {
            throw new BusinessException("Resident email already exists", HttpStatus.CONFLICT);
        }
        if (residentRepository.existsByRollNumber(req.getRollNumber())) {
            throw new BusinessException("Roll number already exists", HttpStatus.CONFLICT);
        }

        User linkedUser = null;
        if (req.isCreateLoginAccount()) {
            Role residentRole = roleRepository.findByCode("RESIDENT")
                    .orElseThrow(() -> new ResourceNotFoundException("RESIDENT role missing"));
            String username = req.getResidentCode().toLowerCase();
            if (userRepository.existsByUsername(username)) {
                throw new BusinessException("Username already exists for resident code", HttpStatus.CONFLICT);
            }
            String pwd = (req.getInitialPassword() != null && !req.getInitialPassword().isBlank())
                    ? req.getInitialPassword() : "Resident@123";
            linkedUser = userRepository.save(User.builder()
                    .username(username)
                    .email(req.getEmail().trim().toLowerCase())
                    .passwordHash(passwordEncoder.encode(pwd))
                    .fullName(req.getFirstName().trim() + " " + req.getLastName().trim())
                    .phone(req.getPhone())
                    .status("ACTIVE")
                    .roles(Set.of(residentRole))
                    .build());
        }

        Resident saved = residentRepository.save(Resident.builder()
                .user(linkedUser)
                .residentCode(req.getResidentCode().trim().toUpperCase())
                .firstName(req.getFirstName().trim())
                .lastName(req.getLastName().trim())
                .email(req.getEmail().trim().toLowerCase())
                .phone(req.getPhone().trim())
                .gender(req.getGender().toUpperCase())
                .dateOfBirth(req.getDateOfBirth())
                .academicYear(req.getAcademicYear())
                .program(req.getProgram().trim())
                .department(req.getDepartment().trim())
                .rollNumber(req.getRollNumber().trim().toUpperCase())
                .guardianName(req.getGuardianName().trim())
                .guardianPhone(req.getGuardianPhone().trim())
                .emergencyContact(req.getEmergencyContact())
                .address(req.getAddress())
                .eligibilityStatus("ELIGIBLE")
                .admissionDate(req.getAdmissionDate() != null ? req.getAdmissionDate() : LocalDate.now())
                .assignedHostelId(req.getAssignedHostelId())
                .build());

        auditService.logSuccess("RESIDENT", "CREATE_RESIDENT", "Resident", saved.getId(),
                "{\"code\":\"" + saved.getResidentCode() + "\"}");
        return toResidentDto(saved);
    }

    @Transactional
    public ResidentDto updateResident(Long id, UpdateResidentRequest req) {
        Resident r = residentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Resident not found"));
        r.setFirstName(req.getFirstName().trim());
        r.setLastName(req.getLastName().trim());
        r.setPhone(req.getPhone().trim());
        r.setAcademicYear(req.getAcademicYear());
        r.setProgram(req.getProgram().trim());
        r.setDepartment(req.getDepartment().trim());
        r.setGuardianName(req.getGuardianName().trim());
        r.setGuardianPhone(req.getGuardianPhone().trim());
        r.setEmergencyContact(req.getEmergencyContact());
        r.setAddress(req.getAddress());
        if (req.getEligibilityStatus() != null && !req.getEligibilityStatus().isBlank()) {
            r.setEligibilityStatus(req.getEligibilityStatus().toUpperCase());
        }
        r.setAssignedHostelId(req.getAssignedHostelId());
        Resident saved = residentRepository.save(r);
        auditService.logSuccess("RESIDENT", "UPDATE_RESIDENT", "Resident", saved.getId(), "{}");
        return toResidentDto(saved);
    }

    // ATTENDANCE
    @Transactional
    public AttendanceDto markAttendance(MarkAttendanceRequest req, Long actorId) {
        Resident resident = residentRepository.findById(req.getResidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Resident not found"));
        Attendance att = attendanceRepository
                .findByResidentIdAndAttendanceDate(resident.getId(), req.getAttendanceDate())
                .orElse(Attendance.builder().resident(resident).attendanceDate(req.getAttendanceDate()).build());
        att.setStatus(req.getStatus().toUpperCase());
        att.setRemarks(req.getRemarks());
        att.setMarkedBy(actorId);
        att.setMarkedAt(Instant.now());
        return toAttendanceDto(attendanceRepository.save(att));
    }

    public List<AttendanceDto> getAttendanceByDate(LocalDate date) {
        return attendanceRepository.findByAttendanceDate(date).stream().map(this::toAttendanceDto).toList();
    }

    public Page<AttendanceDto> getResidentAttendance(Long residentId, Pageable pageable) {
        return attendanceRepository.findByResidentIdOrderByAttendanceDateDesc(residentId, pageable)
                .map(this::toAttendanceDto);
    }

    // LEAVE REQUESTS: Draft -> Submitted -> Under Review -> Approved/Rejected -> Completed/Cancelled
    @Transactional
    public LeaveRequestDto createLeave(Long userId, CreateLeaveRequest req) {
        if (req.getEndDate().isBefore(req.getStartDate())) {
            throw new BusinessException("End date cannot be before start date");
        }
        Resident resident = requireResidentByUserId(userId);
        String initialStatus = req.isSubmitImmediately() ? "SUBMITTED" : "DRAFT";
        LeaveRequest lr = leaveRequestRepository.save(LeaveRequest.builder()
                .resident(resident)
                .leaveType(req.getLeaveType().toUpperCase())
                .reason(req.getReason().trim())
                .startDate(req.getStartDate())
                .endDate(req.getEndDate())
                .status(initialStatus)
                .build());
        auditService.logSuccess("LEAVE", "CREATE_LEAVE", "LeaveRequest", lr.getId(), "{\"status\":\"" + initialStatus + "\"}");
        return toLeaveDto(lr);
    }

    @Transactional
    public LeaveRequestDto submitLeave(Long id, Long userId) {
        LeaveRequest lr = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found"));
        ensureOwner(lr.getResident(), userId);
        if (!"DRAFT".equals(lr.getStatus())) {
            throw new BusinessException("Only DRAFT leave requests can be submitted");
        }
        lr.setStatus("SUBMITTED");
        return toLeaveDto(leaveRequestRepository.save(lr));
    }

    @Transactional
    public LeaveRequestDto reviewLeave(Long id, ReviewDecisionRequest req, Long reviewerId) {
        LeaveRequest lr = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found"));
        String decision = req.getDecision().toUpperCase();
        if (!List.of("UNDER_REVIEW", "APPROVED", "REJECTED", "COMPLETED").contains(decision)) {
            throw new BusinessException("Invalid leave review decision: " + decision);
        }
        if ("COMPLETED".equals(decision) && !"APPROVED".equals(lr.getStatus())) {
            throw new BusinessException("Only APPROVED leave can be marked COMPLETED");
        }
        if (List.of("APPROVED", "REJECTED", "UNDER_REVIEW").contains(decision)
                && !List.of("SUBMITTED", "UNDER_REVIEW").contains(lr.getStatus())) {
            throw new BusinessException("Leave request is not pending review (current: " + lr.getStatus() + ")");
        }
        lr.setStatus(decision);
        lr.setReviewerId(reviewerId);
        lr.setReviewComment(req.getComment());
        lr.setReviewedAt(Instant.now());
        LeaveRequest saved = leaveRequestRepository.save(lr);

        auditService.logSuccess("LEAVE", "REVIEW_LEAVE", "LeaveRequest", saved.getId(), "{\"decision\":\"" + decision + "\"}");
        if (lr.getResident().getUser() != null) {
            notificationService.sendToUser(lr.getResident().getUser().getId(),
                    "Leave Request " + decision,
                    "Your leave request (" + lr.getStartDate() + " to " + lr.getEndDate() + ") status is now " + decision + ".",
                    "LEAVE", "LeaveRequest", saved.getId(), reviewerId);
        }
        return toLeaveDto(saved);
    }

    @Transactional
    public LeaveRequestDto cancelLeave(Long id, Long userId) {
        LeaveRequest lr = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found"));
        ensureOwner(lr.getResident(), userId);
        if (!List.of("DRAFT", "SUBMITTED", "UNDER_REVIEW").contains(lr.getStatus())) {
            throw new BusinessException("Cannot cancel leave in status: " + lr.getStatus());
        }
        lr.setStatus("CANCELLED");
        return toLeaveDto(leaveRequestRepository.save(lr));
    }

    public Page<LeaveRequestDto> listLeaves(String status, CustomUserDetails actor, Pageable pageable) {
        if (!actor.hasPermission("LEAVE:APPROVE") && !actor.hasPermission("LEAVE:VIEW")) {
            Resident r = requireResidentByUserId(actor.getId());
            return leaveRequestRepository.findByResidentIdOrderByCreatedAtDesc(r.getId(), pageable).map(this::toLeaveDto);
        }
        if (actor.hasRole("RESIDENT") && !actor.hasPermission("LEAVE:APPROVE") && !actor.hasRole("SECURITY_STAFF")) {
            Resident r = requireResidentByUserId(actor.getId());
            return leaveRequestRepository.findByResidentIdOrderByCreatedAtDesc(r.getId(), pageable).map(this::toLeaveDto);
        }
        if (status != null && !status.isBlank()) {
            return leaveRequestRepository.findByStatusOrderByCreatedAtDesc(status.toUpperCase(), pageable).map(this::toLeaveDto);
        }
        return leaveRequestRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toLeaveDto);
    }

    // OUTPASSES: Requested -> Pending Approval -> Approved/Rejected -> Verified at Exit -> Return Recorded -> Closed
    @Transactional
    public OutpassDto createOutpass(Long userId, CreateOutpassRequest req) {
        if (!req.getExpectedReturn().isAfter(req.getExpectedDeparture())) {
            throw new BusinessException("Expected return must be after expected departure");
        }
        Resident resident = requireResidentByUserId(userId);
        String code = "OP-" + System.currentTimeMillis() % 1000000;
        Outpass op = outpassRepository.save(Outpass.builder()
                .resident(resident)
                .outpassCode(code)
                .purpose(req.getPurpose().trim())
                .destination(req.getDestination().trim())
                .expectedDeparture(req.getExpectedDeparture())
                .expectedReturn(req.getExpectedReturn())
                .status("PENDING_APPROVAL")
                .build());
        auditService.logSuccess("OUTPASS", "CREATE_OUTPASS", "Outpass", op.getId(), "{\"code\":\"" + code + "\"}");
        return toOutpassDto(op);
    }

    @Transactional
    public OutpassDto approveOrRejectOutpass(Long id, ReviewDecisionRequest req, Long actorId) {
        Outpass op = outpassRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Outpass not found"));
        String decision = req.getDecision().toUpperCase();
        if (!List.of("APPROVED", "REJECTED").contains(decision)) {
            throw new BusinessException("Decision must be APPROVED or REJECTED");
        }
        if (!List.of("REQUESTED", "PENDING_APPROVAL").contains(op.getStatus())) {
            throw new BusinessException("Outpass is not pending approval");
        }
        op.setStatus(decision);
        op.setApprovedBy(actorId);
        op.setApprovalComment(req.getComment());
        op.setApprovedAt(Instant.now());
        Outpass saved = outpassRepository.save(op);

        auditService.logSuccess("OUTPASS", "APPROVE_OUTPASS", "Outpass", saved.getId(), "{\"decision\":\"" + decision + "\"}");
        if (op.getResident().getUser() != null) {
            notificationService.sendToUser(op.getResident().getUser().getId(),
                    "Outpass " + decision,
                    "Outpass " + op.getOutpassCode() + " to " + op.getDestination() + " has been " + decision + ".",
                    "OUTPASS", "Outpass", saved.getId(), actorId);
        }
        return toOutpassDto(saved);
    }

    @Transactional
    public OutpassDto verifyExit(Long id, Long securityUserId) {
        Outpass op = outpassRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Outpass not found"));
        if (!"APPROVED".equals(op.getStatus())) {
            throw new BusinessException("Security can only verify exit for an APPROVED outpass (current: " + op.getStatus() + ")");
        }
        op.setStatus("VERIFIED_AT_EXIT");
        op.setActualExitAt(Instant.now());
        op.setExitVerifiedBy(securityUserId);
        Outpass saved = outpassRepository.save(op);
        auditService.logSuccess("OUTPASS", "VERIFY_EXIT", "Outpass", saved.getId(), "{\"code\":\"" + op.getOutpassCode() + "\"}");
        return toOutpassDto(saved);
    }

    @Transactional
    public OutpassDto recordReturn(Long id, Long securityUserId) {
        Outpass op = outpassRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Outpass not found"));
        if (!"VERIFIED_AT_EXIT".equals(op.getStatus())) {
            throw new BusinessException("Return can only be recorded after exit verification");
        }
        op.setStatus("CLOSED");
        op.setActualReturnAt(Instant.now());
        op.setReturnVerifiedBy(securityUserId);
        Outpass saved = outpassRepository.save(op);
        auditService.logSuccess("OUTPASS", "RECORD_RETURN", "Outpass", saved.getId(), "{\"code\":\"" + op.getOutpassCode() + "\"}");
        return toOutpassDto(saved);
    }

    public Page<OutpassDto> listOutpasses(String status, CustomUserDetails actor, Pageable pageable) {
        if (actor.hasRole("RESIDENT") && !actor.hasPermission("OUTPASS:APPROVE") && !actor.hasPermission("OUTPASS:VERIFY_GATE")) {
            Resident r = requireResidentByUserId(actor.getId());
            return outpassRepository.findByResidentIdOrderByCreatedAtDesc(r.getId(), pageable).map(this::toOutpassDto);
        }
        if (actor.hasPermission("OUTPASS:VERIFY_GATE") && !actor.hasPermission("OUTPASS:APPROVE")) {
            // Security only views approved / active gate verification records
            if (status != null && List.of("APPROVED", "VERIFIED_AT_EXIT", "RETURN_RECORDED", "CLOSED").contains(status.toUpperCase())) {
                return outpassRepository.findByStatusOrderByCreatedAtDesc(status.toUpperCase(), pageable).map(this::toOutpassDto);
            }
            return outpassRepository.findByStatusInOrderByExpectedDepartureAsc(
                    List.of("APPROVED", "VERIFIED_AT_EXIT", "RETURN_RECORDED", "CLOSED"), pageable).map(this::toOutpassDto);
        }
        if (status != null && !status.isBlank()) {
            return outpassRepository.findByStatusOrderByCreatedAtDesc(status.toUpperCase(), pageable).map(this::toOutpassDto);
        }
        return outpassRepository.findAllByOrderByCreatedAtDesc(pageable).map(this::toOutpassDto);
    }

    private void ensureOwner(Resident resident, Long userId) {
        if (resident.getUser() == null || !resident.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You can only modify your own requests");
        }
    }

    public ResidentDto toResidentDto(Resident r) {
        RoomAllocation active = allocationRepository.findByResidentIdAndStatus(r.getId(), "ACTIVE").orElse(null);
        return ResidentDto.builder()
                .id(r.getId())
                .userId(r.getUser() != null ? r.getUser().getId() : null)
                .residentCode(r.getResidentCode())
                .firstName(r.getFirstName())
                .lastName(r.getLastName())
                .fullName(r.getFullName())
                .email(r.getEmail())
                .phone(r.getPhone())
                .gender(r.getGender())
                .dateOfBirth(r.getDateOfBirth())
                .academicYear(r.getAcademicYear())
                .program(r.getProgram())
                .department(r.getDepartment())
                .rollNumber(r.getRollNumber())
                .guardianName(r.getGuardianName())
                .guardianPhone(r.getGuardianPhone())
                .emergencyContact(r.getEmergencyContact())
                .address(r.getAddress())
                .eligibilityStatus(r.getEligibilityStatus())
                .admissionDate(r.getAdmissionDate())
                .assignedHostelId(r.getAssignedHostelId())
                .activeHostelName(active != null ? active.getHostel().getName() : null)
                .activeRoomNumber(active != null ? active.getRoom().getRoomNumber() : null)
                .activeBedNumber(active != null ? active.getBed().getBedNumber() : null)
                .build();
    }

    private AttendanceDto toAttendanceDto(Attendance a) {
        return AttendanceDto.builder()
                .id(a.getId())
                .residentId(a.getResident().getId())
                .residentCode(a.getResident().getResidentCode())
                .residentName(a.getResident().getFullName())
                .attendanceDate(a.getAttendanceDate())
                .status(a.getStatus())
                .remarks(a.getRemarks())
                .markedAt(a.getMarkedAt())
                .build();
    }

    private LeaveRequestDto toLeaveDto(LeaveRequest l) {
        return LeaveRequestDto.builder()
                .id(l.getId())
                .residentId(l.getResident().getId())
                .residentCode(l.getResident().getResidentCode())
                .residentName(l.getResident().getFullName())
                .leaveType(l.getLeaveType())
                .reason(l.getReason())
                .startDate(l.getStartDate())
                .endDate(l.getEndDate())
                .status(l.getStatus())
                .reviewerId(l.getReviewerId())
                .reviewComment(l.getReviewComment())
                .reviewedAt(l.getReviewedAt())
                .createdAt(l.getCreatedAt())
                .build();
    }

    private OutpassDto toOutpassDto(Outpass o) {
        return OutpassDto.builder()
                .id(o.getId())
                .residentId(o.getResident().getId())
                .residentCode(o.getResident().getResidentCode())
                .residentName(o.getResident().getFullName())
                .outpassCode(o.getOutpassCode())
                .purpose(o.getPurpose())
                .destination(o.getDestination())
                .expectedDeparture(o.getExpectedDeparture())
                .expectedReturn(o.getExpectedReturn())
                .actualExitAt(o.getActualExitAt())
                .actualReturnAt(o.getActualReturnAt())
                .status(o.getStatus())
                .approvedBy(o.getApprovedBy())
                .approvalComment(o.getApprovalComment())
                .approvedAt(o.getApprovedAt())
                .exitVerifiedBy(o.getExitVerifiedBy())
                .returnVerifiedBy(o.getReturnVerifiedBy())
                .createdAt(o.getCreatedAt())
                .build();
    }
}
