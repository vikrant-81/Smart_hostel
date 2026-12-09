package com.smartcampus.hostel.module.utility.service;

import com.smartcampus.hostel.common.BusinessException;
import com.smartcampus.hostel.common.ResourceNotFoundException;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.settings.service.SystemSettingService;
import com.smartcampus.hostel.module.utility.entity.*;
import com.smartcampus.hostel.module.utility.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UtilityService {

    private final UtilityMeterRepository meterRepository;
    private final UtilityReadingRepository readingRepository;
    private final UtilityExpenseRepository expenseRepository;
    private final SystemSettingService settingService;
    private final AuditService auditService;

    public List<UtilityMeter> listMeters(String utilityType) {
        if (utilityType != null && !utilityType.isBlank()) {
            return meterRepository.findByUtilityType(utilityType.toUpperCase());
        }
        return meterRepository.findAll();
    }

    @Transactional
    public UtilityMeter createMeter(String code, String utilityType, Long hostelId, Long buildingId, String locationDesc, String unit) {
        if (meterRepository.existsByMeterCode(code.trim().toUpperCase())) {
            throw new BusinessException("Meter code already exists", HttpStatus.CONFLICT);
        }
        String type = utilityType.toUpperCase();
        String resolvedUnit = (unit != null && !unit.isBlank()) ? unit.toUpperCase() : ("ELECTRICITY".equals(type) ? "KWH" : "KL");
        return meterRepository.save(UtilityMeter.builder()
                .meterCode(code.trim().toUpperCase())
                .utilityType(type)
                .hostelId(hostelId)
                .buildingId(buildingId)
                .locationDescription(locationDesc.trim())
                .unit(resolvedUnit)
                .status("ACTIVE")
                .build());
    }

    @Transactional
    public UtilityReading recordReading(Long meterId, LocalDate readingDate, String billingMonth,
                                        BigDecimal currentReading, BigDecimal ratePerUnit, Long actorId) {
        UtilityMeter meter = meterRepository.findById(meterId)
                .orElseThrow(() -> new ResourceNotFoundException("Utility meter not found"));

        List<UtilityReading> priorReadings = readingRepository.findByMeterIdOrderByReadingDateDescIdDesc(meterId);
        BigDecimal prevReading = priorReadings.isEmpty() ? BigDecimal.ZERO : priorReadings.get(0).getCurrentReading();

        if (currentReading.compareTo(prevReading) < 0) {
            throw new BusinessException("Current reading (" + currentReading + ") cannot be less than previous reading (" + prevReading + ")");
        }

        BigDecimal consumption = currentReading.subtract(prevReading).setScale(2, RoundingMode.HALF_UP);

        boolean anomaly = false;
        String anomalyReason = null;
        if (priorReadings.size() >= 2) {
            BigDecimal avg = priorReadings.stream().limit(3)
                    .map(UtilityReading::getConsumption)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(Math.min(3, priorReadings.size())), 2, RoundingMode.HALF_UP);
            double mult = settingService.getDouble("utility.anomaly_multiplier", 1.5);
            if (avg.compareTo(BigDecimal.ZERO) > 0
                    && consumption.compareTo(avg.multiply(BigDecimal.valueOf(mult))) > 0) {
                anomaly = true;
                anomalyReason = "Consumption " + consumption + " " + meter.getUnit()
                        + " exceeds " + mult + "x trailing average (" + avg + ") — flagged for human review";
            }
        }

        UtilityReading saved = readingRepository.save(UtilityReading.builder()
                .meter(meter)
                .readingDate(readingDate != null ? readingDate : LocalDate.now())
                .billingMonth(billingMonth)
                .previousReading(prevReading)
                .currentReading(currentReading)
                .consumption(consumption)
                .anomalyFlagged(anomaly)
                .anomalyReason(anomalyReason)
                .anomalyReviewed(false)
                .recordedBy(actorId)
                .build());

        if (ratePerUnit != null && ratePerUnit.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal amount = consumption.multiply(ratePerUnit).setScale(2, RoundingMode.HALF_UP);
            expenseRepository.save(UtilityExpense.builder()
                    .meter(meter)
                    .utilityReadingId(saved.getId())
                    .billingMonth(billingMonth)
                    .ratePerUnit(ratePerUnit)
                    .amount(amount)
                    .status("RECORDED")
                    .recordedBy(actorId)
                    .build());
        }

        auditService.logSuccess("UTILITY", "RECORD_READING", "UtilityReading", saved.getId(),
                "{\"meter\":\"" + meter.getMeterCode() + "\",\"consumption\":" + consumption + ",\"anomaly\":" + anomaly + "}");
        return saved;
    }

    @Transactional
    public UtilityReading markAnomalyReviewed(Long readingId) {
        UtilityReading r = readingRepository.findById(readingId)
                .orElseThrow(() -> new ResourceNotFoundException("Utility reading not found"));
        r.setAnomalyReviewed(true);
        return readingRepository.save(r);
    }

    public List<UtilityReading> listReadings(Long meterId) {
        return meterId != null
                ? readingRepository.findByMeterIdOrderByReadingDateDescIdDesc(meterId)
                : readingRepository.findAllByOrderByReadingDateDescIdDesc();
    }

    public List<UtilityExpense> listExpenses() {
        return expenseRepository.findAllByOrderByBillingMonthDescIdDesc();
    }
}
