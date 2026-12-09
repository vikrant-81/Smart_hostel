package com.smartcampus.hostel.module.utility.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.module.utility.entity.*;
import com.smartcampus.hostel.module.utility.service.UtilityService;
import com.smartcampus.hostel.security.CustomUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/utility-readings")
@RequiredArgsConstructor
public class UtilityController {

    private final UtilityService utilityService;

    @GetMapping("/meters")
    @PreAuthorize("hasAnyAuthority('UTILITY:MANAGE','UTILITY:VIEW')")
    public ApiResponse<List<UtilityMeter>> meters(@RequestParam(required = false) String type) {
        return ApiResponse.ok(utilityService.listMeters(type));
    }

    @PostMapping("/meters")
    @PreAuthorize("hasAuthority('UTILITY:MANAGE')")
    public ApiResponse<UtilityMeter> createMeter(@Valid @RequestBody CreateMeterReq req) {
        return ApiResponse.ok("Utility meter created", utilityService.createMeter(
                req.meterCode, req.utilityType, req.hostelId, req.buildingId, req.locationDescription, req.unit));
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('UTILITY:MANAGE','UTILITY:VIEW')")
    public ApiResponse<List<UtilityReading>> readings(@RequestParam(required = false) Long meterId) {
        return ApiResponse.ok(utilityService.listReadings(meterId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('UTILITY:MANAGE')")
    public ApiResponse<UtilityReading> recordReading(@Valid @RequestBody RecordReadingReq req,
                                                     @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Utility reading recorded", utilityService.recordReading(
                req.meterId, req.readingDate, req.billingMonth, req.currentReading, req.ratePerUnit, user.getId()));
    }

    @PostMapping("/{id}/review-anomaly")
    @PreAuthorize("hasAuthority('UTILITY:MANAGE')")
    public ApiResponse<UtilityReading> reviewAnomaly(@PathVariable Long id) {
        return ApiResponse.ok("Anomaly marked reviewed", utilityService.markAnomalyReviewed(id));
    }

    @GetMapping("/expenses")
    @PreAuthorize("hasAnyAuthority('UTILITY:MANAGE','UTILITY:VIEW')")
    public ApiResponse<List<UtilityExpense>> expenses() {
        return ApiResponse.ok(utilityService.listExpenses());
    }

    @Data public static class CreateMeterReq {
        @NotBlank String meterCode; @NotBlank String utilityType; @NotNull Long hostelId; Long buildingId;
        @NotBlank String locationDescription; String unit;
    }
    @Data public static class RecordReadingReq {
        @NotNull Long meterId; LocalDate readingDate; @NotBlank String billingMonth;
        @NotNull @DecimalMin("0.00") BigDecimal currentReading; BigDecimal ratePerUnit;
    }
}
