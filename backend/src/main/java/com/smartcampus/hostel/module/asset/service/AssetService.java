package com.smartcampus.hostel.module.asset.service;

import com.smartcampus.hostel.common.BusinessException;
import com.smartcampus.hostel.common.ResourceNotFoundException;
import com.smartcampus.hostel.module.asset.entity.*;
import com.smartcampus.hostel.module.asset.repository.*;
import com.smartcampus.hostel.module.audit.service.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AssetService {

    private final AssetRepository assetRepository;
    private final AssetMovementRepository movementRepository;
    private final AssetMaintenanceRepository maintenanceRepository;
    private final AuditService auditService;

    public Page<Asset> listAssets(String status, Pageable pageable) {
        if (status != null && !status.isBlank()) {
            return assetRepository.findByLifecycleStatusOrderByIdDesc(status.toUpperCase(), pageable);
        }
        return assetRepository.findAll(pageable);
    }

    @Transactional
    public Asset createAsset(String code, String name, String category, Long hostelId, Long roomId,
                             String locationLabel, String conditionStatus, LocalDate purchaseDate,
                             BigDecimal purchaseCost, String serialNumber) {
        if (assetRepository.existsByAssetCode(code.trim().toUpperCase())) {
            throw new BusinessException("Asset code already exists", HttpStatus.CONFLICT);
        }
        Asset a = assetRepository.save(Asset.builder()
                .assetCode(code.trim().toUpperCase())
                .name(name.trim())
                .category(category.toUpperCase())
                .hostelId(hostelId)
                .roomId(roomId)
                .locationLabel(locationLabel.trim())
                .conditionStatus(conditionStatus != null ? conditionStatus.toUpperCase() : "GOOD")
                .lifecycleStatus("AVAILABLE")
                .purchaseDate(purchaseDate)
                .purchaseCost(purchaseCost)
                .serialNumber(serialNumber)
                .build());
        auditService.logSuccess("ASSET", "CREATE_ASSET", "Asset", a.getId(), "{\"code\":\"" + a.getAssetCode() + "\"}");
        return a;
    }

    @Transactional
    public AssetMovement recordMovement(Long assetId, String movementType, String toLocation, Long residentId, String remarks, Long actorId) {
        Asset asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found"));
        if ("RETIRED".equals(asset.getLifecycleStatus())) {
            throw new BusinessException("Retired asset cannot be moved");
        }
        String type = movementType.toUpperCase();
        String fromLoc = asset.getLocationLabel();

        switch (type) {
            case "ISSUE" -> {
                if ("UNDER_MAINTENANCE".equals(asset.getLifecycleStatus())) {
                    throw new BusinessException("Cannot issue an asset that is under maintenance");
                }
                asset.setLifecycleStatus("ASSIGNED");
                asset.setAssignedToResidentId(residentId);
                if (toLocation != null && !toLocation.isBlank()) asset.setLocationLabel(toLocation.trim());
            }
            case "RETURN" -> {
                asset.setLifecycleStatus("AVAILABLE");
                asset.setAssignedToResidentId(null);
                if (toLocation != null && !toLocation.isBlank()) asset.setLocationLabel(toLocation.trim());
            }
            case "TRANSFER" -> {
                if (toLocation == null || toLocation.isBlank()) {
                    throw new BusinessException("Target location required for transfer");
                }
                asset.setLocationLabel(toLocation.trim());
            }
            case "RETIRE" -> {
                asset.setLifecycleStatus("RETIRED");
                asset.setAssignedToResidentId(null);
            }
            default -> throw new BusinessException("Invalid asset movement type: " + type);
        }
        assetRepository.save(asset);

        AssetMovement movement = movementRepository.save(AssetMovement.builder()
                .asset(asset)
                .movementType(type)
                .fromLocation(fromLoc)
                .toLocation(asset.getLocationLabel())
                .residentId(residentId)
                .remarks(remarks)
                .movedBy(actorId)
                .movedAt(Instant.now())
                .build());
        auditService.logSuccess("ASSET", "MOVE_ASSET", "Asset", asset.getId(), "{\"type\":\"" + type + "\"}");
        return movement;
    }

    @Transactional
    public AssetMaintenance recordMaintenance(Long assetId, Long workOrderId, LocalDate date, String description,
                                              BigDecimal cost, String newStatus, LocalDate nextDueDate, Long actorId) {
        Asset asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new ResourceNotFoundException("Asset not found"));
        if (newStatus != null && !newStatus.isBlank()) {
            asset.setLifecycleStatus(newStatus.toUpperCase());
            assetRepository.save(asset);
        }
        return maintenanceRepository.save(AssetMaintenance.builder()
                .asset(asset)
                .workOrderId(workOrderId)
                .maintenanceDate(date != null ? date : LocalDate.now())
                .description(description)
                .cost(cost != null ? cost : BigDecimal.ZERO)
                .performedBy(actorId)
                .nextDueDate(nextDueDate)
                .build());
    }

    public List<AssetMovement> getMovements(Long assetId) { return movementRepository.findByAssetIdOrderByMovedAtDesc(assetId); }
    public List<AssetMaintenance> getMaintenances(Long assetId) { return maintenanceRepository.findByAssetIdOrderByMaintenanceDateDesc(assetId); }
}
