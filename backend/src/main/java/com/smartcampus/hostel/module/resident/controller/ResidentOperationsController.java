package com.smartcampus.hostel.module.resident.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.common.PageResponse;
import com.smartcampus.hostel.module.hostel.dto.HostelDtos.AllocationDto;
import com.smartcampus.hostel.module.hostel.service.HostelService;
import com.smartcampus.hostel.module.resident.dto.ResidentDtos.*;
import com.smartcampus.hostel.module.resident.service.ResidentService;
import com.smartcampus.hostel.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class ResidentOperationsController {

    private final ResidentService residentService;
    private final HostelService hostelService;

    @GetMapping("/api/residents")
    @PreAuthorize("hasAnyAuthority('RESIDENT:VIEW','RESIDENT:MANAGE')")
    public ApiResponse<PageResponse<ResidentDto>> listResidents(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long hostelId,
            @RequestParam(required = false) Integer year,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(PageResponse.from(
                residentService.searchResidents(q, hostelId, year, PageRequest.of(page, size))));
    }

    @GetMapping("/api/residents/me")
    @PreAuthorize("hasAuthority('RESIDENT:SELF')")
    public ApiResponse<ResidentDto> myProfile(@AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(residentService.getMyProfile(user.getId()));
    }

    @GetMapping("/api/residents/{id}")
    @PreAuthorize("hasAnyAuthority('RESIDENT:VIEW','RESIDENT:MANAGE','RESIDENT:SELF')")
    public ApiResponse<ResidentDto> getResident(@PathVariable Long id,
                                                @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(residentService.getResident(id, user));
    }

    @GetMapping("/api/residents/{id}/allocations")
    @PreAuthorize("hasAnyAuthority('RESIDENT:VIEW','RESIDENT:MANAGE','RESIDENT:SELF')")
    public ApiResponse<List<AllocationDto>> getResidentAllocations(@PathVariable Long id,
                                                                   @AuthenticationPrincipal CustomUserDetails user) {
        residentService.getResident(id, user); // enforces self/view authorization
        return ApiResponse.ok(hostelService.getResidentHistory(id));
    }

    @PostMapping("/api/residents")
    @PreAuthorize("hasAuthority('RESIDENT:MANAGE')")
    public ApiResponse<ResidentDto> createResident(@Valid @RequestBody CreateResidentRequest req) {
        return ApiResponse.ok("Resident registered", residentService.createResident(req));
    }

    @PutMapping("/api/residents/{id}")
    @PreAuthorize("hasAuthority('RESIDENT:MANAGE')")
    public ApiResponse<ResidentDto> updateResident(@PathVariable Long id,
                                                   @Valid @RequestBody UpdateResidentRequest req) {
        return ApiResponse.ok("Resident updated", residentService.updateResident(id, req));
    }

    // ATTENDANCE
    @PostMapping("/api/attendance")
    @PreAuthorize("hasAuthority('ATTENDANCE:MANAGE')")
    public ApiResponse<AttendanceDto> markAttendance(@Valid @RequestBody MarkAttendanceRequest req,
                                                     @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Attendance recorded", residentService.markAttendance(req, user.getId()));
    }

    @GetMapping("/api/attendance")
    @PreAuthorize("hasAnyAuthority('ATTENDANCE:MANAGE','ATTENDANCE:VIEW')")
    public ApiResponse<List<AttendanceDto>> byDate(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal CustomUserDetails user) {
        if (user.hasRole("RESIDENT") && !user.hasPermission("ATTENDANCE:MANAGE")) {
            Long resId = residentService.requireResidentByUserId(user.getId()).getId();
            return ApiResponse.ok(residentService.getResidentAttendance(resId, PageRequest.of(0, 60)).getContent());
        }
        return ApiResponse.ok(residentService.getAttendanceByDate(date != null ? date : LocalDate.now()));
    }

    @GetMapping("/api/attendance/resident/{residentId}")
    @PreAuthorize("hasAnyAuthority('ATTENDANCE:MANAGE','ATTENDANCE:VIEW')")
    public ApiResponse<PageResponse<AttendanceDto>> residentAttendance(
            @PathVariable Long residentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size,
            @AuthenticationPrincipal CustomUserDetails user) {
        residentService.getResident(residentId, user);
        return ApiResponse.ok(PageResponse.from(
                residentService.getResidentAttendance(residentId, PageRequest.of(page, size))));
    }

    // LEAVES
    @GetMapping("/api/leaves")
    @PreAuthorize("hasAnyAuthority('LEAVE:APPROVE','LEAVE:VIEW','LEAVE:APPLY')")
    public ApiResponse<PageResponse<LeaveRequestDto>> listLeaves(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(PageResponse.from(
                residentService.listLeaves(status, user, PageRequest.of(page, size))));
    }

    @PostMapping("/api/leaves")
    @PreAuthorize("hasAuthority('LEAVE:APPLY')")
    public ApiResponse<LeaveRequestDto> createLeave(@Valid @RequestBody CreateLeaveRequest req,
                                                    @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Leave request saved", residentService.createLeave(user.getId(), req));
    }

    @PostMapping("/api/leaves/{id}/submit")
    @PreAuthorize("hasAuthority('LEAVE:APPLY')")
    public ApiResponse<LeaveRequestDto> submitLeave(@PathVariable Long id,
                                                    @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Leave submitted", residentService.submitLeave(id, user.getId()));
    }

    @PostMapping("/api/leaves/{id}/review")
    @PreAuthorize("hasAuthority('LEAVE:APPROVE')")
    public ApiResponse<LeaveRequestDto> reviewLeave(@PathVariable Long id,
                                                    @Valid @RequestBody ReviewDecisionRequest req,
                                                    @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Leave updated", residentService.reviewLeave(id, req, user.getId()));
    }

    @PostMapping("/api/leaves/{id}/cancel")
    @PreAuthorize("hasAuthority('LEAVE:APPLY')")
    public ApiResponse<LeaveRequestDto> cancelLeave(@PathVariable Long id,
                                                    @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Leave cancelled", residentService.cancelLeave(id, user.getId()));
    }

    // OUTPASSES
    @GetMapping("/api/outpasses")
    @PreAuthorize("hasAnyAuthority('OUTPASS:APPROVE','OUTPASS:VERIFY_GATE','OUTPASS:APPLY')")
    public ApiResponse<PageResponse<OutpassDto>> listOutpasses(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(PageResponse.from(
                residentService.listOutpasses(status, user, PageRequest.of(page, size))));
    }

    @PostMapping("/api/outpasses")
    @PreAuthorize("hasAuthority('OUTPASS:APPLY')")
    public ApiResponse<OutpassDto> createOutpass(@Valid @RequestBody CreateOutpassRequest req,
                                                 @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Outpass requested", residentService.createOutpass(user.getId(), req));
    }

    @PostMapping("/api/outpasses/{id}/decision")
    @PreAuthorize("hasAuthority('OUTPASS:APPROVE')")
    public ApiResponse<OutpassDto> decideOutpass(@PathVariable Long id,
                                                 @Valid @RequestBody ReviewDecisionRequest req,
                                                 @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Outpass decision recorded", residentService.approveOrRejectOutpass(id, req, user.getId()));
    }

    @PostMapping("/api/outpasses/{id}/verify-exit")
    @PreAuthorize("hasAuthority('OUTPASS:VERIFY_GATE')")
    public ApiResponse<OutpassDto> verifyExit(@PathVariable Long id,
                                              @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Exit verified", residentService.verifyExit(id, user.getId()));
    }

    @PostMapping("/api/outpasses/{id}/record-return")
    @PreAuthorize("hasAuthority('OUTPASS:VERIFY_GATE')")
    public ApiResponse<OutpassDto> recordReturn(@PathVariable Long id,
                                                @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Return recorded", residentService.recordReturn(id, user.getId()));
    }
}
