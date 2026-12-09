package com.smartcampus.hostel.module.report.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.module.report.service.ReportService;
import com.smartcampus.hostel.module.report.service.ReportService.*;
import com.smartcampus.hostel.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/admin-dashboard")
    @PreAuthorize("hasAnyAuthority('REPORT:ADMIN','REPORT:DEPT')")
    public ApiResponse<AdminDashboardDto> adminDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(reportService.getAdminDashboard(from, to, user));
    }

    @GetMapping("/resident-dashboard")
    @PreAuthorize("hasAuthority('RESIDENT:SELF')")
    public ApiResponse<ResidentDashboardDto> residentDashboard(@AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(reportService.getResidentDashboard(user));
    }
}
