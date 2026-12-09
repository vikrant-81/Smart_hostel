package com.smartcampus.hostel.module.medical.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.common.PageResponse;
import com.smartcampus.hostel.module.medical.dto.MedicalDtos.*;
import com.smartcampus.hostel.module.medical.entity.StockMovement;
import com.smartcampus.hostel.module.medical.service.MedicalService;
import com.smartcampus.hostel.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class MedicalController {

    private final MedicalService medicalService;

    @GetMapping("/api/medical-visits")
    @PreAuthorize("hasAnyAuthority('MEDICAL:MANAGE','MEDICAL:VIEW_SUMMARY')")
    public ApiResponse<PageResponse<MedicalVisitDto>> listVisits(
            @RequestParam(required = false) Long residentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(PageResponse.from(
                medicalService.listVisits(residentId, user, PageRequest.of(page, size))));
    }

    @PostMapping("/api/medical-visits")
    @PreAuthorize("hasAuthority('MEDICAL:MANAGE')")
    public ApiResponse<MedicalVisitDto> recordVisit(@Valid @RequestBody CreateMedicalVisitRequest req,
                                                    @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Medical visit recorded", medicalService.recordVisit(req, user.getId()));
    }

    @GetMapping("/api/medicines")
    @PreAuthorize("hasAuthority('MEDICAL:MANAGE')")
    public ApiResponse<List<MedicineDto>> listMedicines() {
        return ApiResponse.ok(medicalService.listMedicines());
    }

    @PostMapping("/api/medicines")
    @PreAuthorize("hasAuthority('MEDICAL:MANAGE')")
    public ApiResponse<MedicineDto> createMedicine(@Valid @RequestBody CreateMedicineRequest req,
                                                   @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Medicine added", medicalService.createMedicine(req, user.getId()));
    }

    @PostMapping("/api/medicines/{id}/movements")
    @PreAuthorize("hasAuthority('MEDICAL:MANAGE')")
    public ApiResponse<MedicineDto> recordMovement(@PathVariable Long id,
                                                   @Valid @RequestBody StockMovementRequest req,
                                                   @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Stock movement recorded", medicalService.recordStockMovement(id, req, user.getId()));
    }

    @GetMapping("/api/medicines/movements")
    @PreAuthorize("hasAuthority('MEDICAL:MANAGE')")
    public ApiResponse<List<StockMovement>> listMovements(@RequestParam(required = false) Long medicineId) {
        return ApiResponse.ok(medicalService.getStockMovements(medicineId));
    }
}
