package com.smartcampus.hostel.module.medical.service;

import com.smartcampus.hostel.common.BusinessException;
import com.smartcampus.hostel.common.ResourceNotFoundException;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.medical.dto.MedicalDtos.*;
import com.smartcampus.hostel.module.medical.entity.*;
import com.smartcampus.hostel.module.medical.repository.*;
import com.smartcampus.hostel.module.resident.entity.Resident;
import com.smartcampus.hostel.module.resident.repository.ResidentRepository;
import com.smartcampus.hostel.module.settings.service.SystemSettingService;
import com.smartcampus.hostel.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MedicalService {

    private final MedicalVisitRepository visitRepository;
    private final MedicineRepository medicineRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ResidentRepository residentRepository;
    private final SystemSettingService settingService;
    private final AuditService auditService;

    @Transactional
    public MedicalVisitDto recordVisit(CreateMedicalVisitRequest req, Long medicalUserId) {
        Resident resident = residentRepository.findById(req.getResidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Resident not found"));

        String visitCode = "MV-" + (System.currentTimeMillis() % 1000000);
        MedicalVisit visit = MedicalVisit.builder()
                .resident(resident)
                .visitCode(visitCode)
                .visitDate(Instant.now())
                .symptoms(req.getSymptoms().trim())
                .diagnosis(req.getDiagnosis().trim())
                .emergency(req.isEmergency())
                .clinicalNotes(req.getClinicalNotes())
                .residentSummary(req.getResidentSummary() != null ? req.getResidentSummary() : req.getDiagnosis())
                .treatedBy(medicalUserId)
                .build();

        if (req.getPrescriptions() != null) {
            for (PrescriptionItemRequest p : req.getPrescriptions()) {
                Medicine med = null;
                if (p.getMedicineId() != null) {
                    med = medicineRepository.findById(p.getMedicineId())
                            .orElseThrow(() -> new ResourceNotFoundException("Medicine not found: " + p.getMedicineId()));
                    if (p.getQuantityDispensed() > 0) {
                        applyStockChange(med, "OUT", p.getQuantityDispensed(), "MedicalVisit", null,
                                "Dispensed for visit " + visitCode, medicalUserId);
                    }
                }
                visit.getPrescriptions().add(Prescription.builder()
                        .medicalVisit(visit)
                        .medicine(med)
                        .medicineName(p.getMedicineName())
                        .dosage(p.getDosage())
                        .frequency(p.getFrequency())
                        .durationDays(p.getDurationDays())
                        .quantityDispensed(p.getQuantityDispensed())
                        .instructions(p.getInstructions())
                        .build());
            }
        }

        MedicalVisit saved = visitRepository.save(visit);
        auditService.logSuccess("MEDICAL", "CREATE_MEDICAL_VISIT", "MedicalVisit", saved.getId(),
                "{\"residentId\":" + resident.getId() + ",\"emergency\":" + req.isEmergency() + "}");
        return toVisitDto(saved, false);
    }

    public Page<MedicalVisitDto> listVisits(Long residentId, CustomUserDetails actor, Pageable pageable) {
        boolean isMedicalStaff = actor.hasPermission("MEDICAL:MANAGE");
        if (!isMedicalStaff) {
            // Resident self summary only, subject to configurable policy
            if (!actor.hasPermission("MEDICAL:VIEW_SUMMARY")) {
                throw new AccessDeniedException("Unauthorized to access medical records");
            }
            boolean visible = settingService.getBoolean("medical.resident_summary_visible", true);
            if (!visible) {
                throw new AccessDeniedException("Resident medical summary viewing is disabled by institutional policy");
            }
            Resident self = residentRepository.findByUserId(actor.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
            if (residentId != null && !residentId.equals(self.getId())) {
                throw new AccessDeniedException("Cannot access another resident's medical records");
            }
            auditService.logSuccess("MEDICAL", "VIEW_OWN_MEDICAL_SUMMARY", "Resident", self.getId(), "{}");
            return visitRepository.findByResidentIdOrderByVisitDateDesc(self.getId(), pageable)
                    .map(v -> toVisitDto(v, true));
        }

        auditService.logSuccess("MEDICAL", "ACCESS_MEDICAL_VISITS", "MedicalVisit", residentId != null ? residentId : "ALL", "{}");
        Page<MedicalVisit> page = residentId != null
                ? visitRepository.findByResidentIdOrderByVisitDateDesc(residentId, pageable)
                : visitRepository.findAllByOrderByVisitDateDesc(pageable);
        return page.map(v -> toVisitDto(v, false));
    }

    public List<MedicineDto> listMedicines() {
        int expDays = settingService.getInt("medical.expiry_alert_days", 30);
        LocalDate cutoff = LocalDate.now().plusDays(expDays);
        return medicineRepository.findAll().stream()
                .map(m -> toMedicineDto(m, cutoff))
                .toList();
    }

    @Transactional
    public MedicineDto createMedicine(CreateMedicineRequest req, Long staffId) {
        if (medicineRepository.existsByMedicineCode(req.getMedicineCode())) {
            throw new BusinessException("Medicine code already exists", HttpStatus.CONFLICT);
        }
        Medicine med = medicineRepository.save(Medicine.builder()
                .medicineCode(req.getMedicineCode().trim().toUpperCase())
                .name(req.getName().trim())
                .category(req.getCategory().trim())
                .unit(req.getUnit().trim())
                .currentStock(0)
                .reorderLevel(req.getReorderLevel())
                .batchNumber(req.getBatchNumber())
                .expiryDate(req.getExpiryDate())
                .unitCost(req.getUnitCost())
                .status("ACTIVE")
                .build());
        if (req.getInitialStock() > 0) {
            applyStockChange(med, "IN", req.getInitialStock(), "InitialStock", med.getId(), "Initial inventory", staffId);
        }
        auditService.logSuccess("MEDICAL", "CREATE_MEDICINE", "Medicine", med.getId(), "{\"code\":\"" + med.getMedicineCode() + "\"}");
        return toMedicineDto(med, LocalDate.now().plusDays(settingService.getInt("medical.expiry_alert_days", 30)));
    }

    @Transactional
    public MedicineDto recordStockMovement(Long medicineId, StockMovementRequest req, Long staffId) {
        Medicine med = medicineRepository.findById(medicineId)
                .orElseThrow(() -> new ResourceNotFoundException("Medicine not found"));
        applyStockChange(med, req.getMovementType().toUpperCase(), req.getQuantity(), "ManualMovement", med.getId(), req.getRemarks(), staffId);
        auditService.logSuccess("MEDICAL", "STOCK_MOVEMENT", "Medicine", med.getId(),
                "{\"type\":\"" + req.getMovementType() + "\",\"qty\":" + req.getQuantity() + "}");
        return toMedicineDto(med, LocalDate.now().plusDays(settingService.getInt("medical.expiry_alert_days", 30)));
    }

    public List<StockMovement> getStockMovements(Long medicineId) {
        return medicineId != null
                ? stockMovementRepository.findByMedicineIdOrderByPerformedAtDesc(medicineId)
                : stockMovementRepository.findTop50ByOrderByPerformedAtDesc();
    }

    @Transactional
    public void applyStockChange(Medicine med, String type, int qty, String refType, Long refId, String remarks, Long staffId) {
        int nextStock;
        switch (type) {
            case "IN" -> nextStock = med.getCurrentStock() + qty;
            case "OUT", "EXPIRED" -> {
                if (med.getCurrentStock() < qty) {
                    throw new BusinessException("Insufficient stock for " + med.getName() + " (available: " + med.getCurrentStock() + ")");
                }
                nextStock = med.getCurrentStock() - qty;
            }
            case "ADJUSTMENT" -> nextStock = qty;
            default -> throw new BusinessException("Invalid stock movement type: " + type);
        }
        med.setCurrentStock(nextStock);
        medicineRepository.save(med);

        stockMovementRepository.save(StockMovement.builder()
                .medicine(med)
                .movementType(type)
                .quantity(qty)
                .balanceAfter(nextStock)
                .referenceType(refType)
                .referenceId(refId)
                .remarks(remarks)
                .performedBy(staffId)
                .performedAt(Instant.now())
                .build());
    }

    private MedicalVisitDto toVisitDto(MedicalVisit v, boolean redactForResident) {
        return MedicalVisitDto.builder()
                .id(v.getId())
                .residentId(v.getResident().getId())
                .residentCode(v.getResident().getResidentCode())
                .residentName(v.getResident().getFullName())
                .visitCode(v.getVisitCode())
                .visitDate(v.getVisitDate())
                .symptoms(v.getSymptoms())
                .diagnosis(v.getDiagnosis())
                .emergency(v.isEmergency())
                .clinicalNotes(redactForResident ? null : v.getClinicalNotes())
                .residentSummary(v.getResidentSummary())
                .treatedBy(v.getTreatedBy())
                .prescriptions(v.getPrescriptions().stream()
                        .map(p -> PrescriptionDto.builder()
                                .id(p.getId())
                                .medicineId(p.getMedicine() != null ? p.getMedicine().getId() : null)
                                .medicineName(p.getMedicineName())
                                .dosage(p.getDosage())
                                .frequency(p.getFrequency())
                                .durationDays(p.getDurationDays())
                                .quantityDispensed(p.getQuantityDispensed())
                                .instructions(p.getInstructions())
                                .build())
                        .toList())
                .build();
    }

    private MedicineDto toMedicineDto(Medicine m, LocalDate expiryCutoff) {
        boolean lowStock = m.getCurrentStock() <= m.getReorderLevel();
        boolean expiringSoon = m.getExpiryDate() != null && !m.getExpiryDate().isAfter(expiryCutoff);
        return MedicineDto.builder()
                .id(m.getId())
                .medicineCode(m.getMedicineCode())
                .name(m.getName())
                .category(m.getCategory())
                .unit(m.getUnit())
                .currentStock(m.getCurrentStock())
                .reorderLevel(m.getReorderLevel())
                .batchNumber(m.getBatchNumber())
                .expiryDate(m.getExpiryDate())
                .unitCost(m.getUnitCost())
                .status(m.getStatus())
                .lowStockAlert(lowStock)
                .expiringSoonAlert(expiringSoon)
                .build();
    }
}
