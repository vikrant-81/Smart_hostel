package com.smartcampus.hostel.module.asset.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.common.PageResponse;
import com.smartcampus.hostel.module.asset.entity.*;
import com.smartcampus.hostel.module.asset.service.AssetService;
import com.smartcampus.hostel.security.CustomUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/assets")
@RequiredArgsConstructor
public class AssetController {

    private final AssetService assetService;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ASSET:MANAGE','ASSET:VIEW')")
    public ApiResponse<PageResponse<Asset>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(PageResponse.from(assetService.listAssets(status, PageRequest.of(page, size))));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ASSET:MANAGE')")
    public ApiResponse<Asset> create(@Valid @RequestBody CreateAssetReq req) {
        return ApiResponse.ok("Asset registered", assetService.createAsset(
                req.assetCode, req.name, req.category, req.hostelId, req.roomId,
                req.locationLabel, req.conditionStatus, req.purchaseDate, req.purchaseCost, req.serialNumber));
    }

    @PostMapping("/{id}/movements")
    @PreAuthorize("hasAuthority('ASSET:MANAGE')")
    public ApiResponse<AssetMovement> move(@PathVariable Long id,
                                           @Valid @RequestBody MoveAssetReq req,
                                           @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Asset movement recorded", assetService.recordMovement(
                id, req.movementType, req.toLocation, req.residentId, req.remarks, user.getId()));
    }

    @GetMapping("/{id}/movements")
    @PreAuthorize("hasAnyAuthority('ASSET:MANAGE','ASSET:VIEW')")
    public ApiResponse<List<AssetMovement>> movements(@PathVariable Long id) {
        return ApiResponse.ok(assetService.getMovements(id));
    }

    @PostMapping("/{id}/maintenance")
    @PreAuthorize("hasAnyAuthority('ASSET:MANAGE','WORK_ORDER:EXECUTE')")
    public ApiResponse<AssetMaintenance> addMaintenance(@PathVariable Long id,
                                                        @Valid @RequestBody AssetMaintReq req,
                                                        @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Asset maintenance logged", assetService.recordMaintenance(
                id, req.workOrderId, req.maintenanceDate, req.description, req.cost, req.newStatus, req.nextDueDate, user.getId()));
    }

    @GetMapping("/{id}/maintenance")
    @PreAuthorize("hasAnyAuthority('ASSET:MANAGE','ASSET:VIEW')")
    public ApiResponse<List<AssetMaintenance>> maintenances(@PathVariable Long id) {
        return ApiResponse.ok(assetService.getMaintenances(id));
    }

    @Data public static class CreateAssetReq {
        @NotBlank String assetCode; @NotBlank String name; @NotBlank String category;
        Long hostelId; Long roomId; @NotBlank String locationLabel;
        String conditionStatus; LocalDate purchaseDate; BigDecimal purchaseCost; String serialNumber;
    }
    @Data public static class MoveAssetReq { @NotBlank String movementType; String toLocation; Long residentId; String remarks; }
    @Data public static class AssetMaintReq { Long workOrderId; LocalDate maintenanceDate; @NotBlank String description; BigDecimal cost; String newStatus; LocalDate nextDueDate; }
}
