package com.smartcampus.hostel;

import com.smartcampus.hostel.common.BusinessException;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.settings.service.SystemSettingService;
import com.smartcampus.hostel.module.utility.entity.UtilityMeter;
import com.smartcampus.hostel.module.utility.entity.UtilityReading;
import com.smartcampus.hostel.module.utility.repository.UtilityExpenseRepository;
import com.smartcampus.hostel.module.utility.repository.UtilityMeterRepository;
import com.smartcampus.hostel.module.utility.repository.UtilityReadingRepository;
import com.smartcampus.hostel.module.utility.service.UtilityService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BusinessRuleUnitTest {

    @Mock private UtilityMeterRepository meterRepository;
    @Mock private UtilityReadingRepository readingRepository;
    @Mock private UtilityExpenseRepository expenseRepository;
    @Mock private SystemSettingService settingService;
    @Mock private AuditService auditService;

    @Test
    void utilityReadingComputesDeltaAndFlagsAnomaly() {
        UtilityService utilityService = new UtilityService(meterRepository, readingRepository, expenseRepository, settingService, auditService);
        UtilityMeter meter = UtilityMeter.builder().id(1L).meterCode("MTR-E1").utilityType("ELECTRICITY").unit("KWH").build();

        when(meterRepository.findById(1L)).thenReturn(Optional.of(meter));
        when(readingRepository.findByMeterIdOrderByReadingDateDescIdDesc(1L)).thenReturn(List.of(
                UtilityReading.builder().currentReading(new BigDecimal("2000")).consumption(new BigDecimal("1000")).build(),
                UtilityReading.builder().currentReading(new BigDecimal("1000")).consumption(new BigDecimal("1000")).build()
        ));
        when(settingService.getDouble("utility.anomaly_multiplier", 1.5)).thenReturn(1.5);
        when(readingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Reading below previous must fail
        assertThatThrownBy(() -> utilityService.recordReading(1L, LocalDate.now(), "2026-12", new BigDecimal("1900"), null, 1L))
                .isInstanceOf(BusinessException.class);

        // Reading with 2000 kWh consumption (> 1.5x avg 1000) flags anomaly
        UtilityReading saved = utilityService.recordReading(1L, LocalDate.now(), "2026-12", new BigDecimal("4000"), null, 1L);
        assertThat(saved.getConsumption()).isEqualByComparingTo("2000.00");
        assertThat(saved.isAnomalyFlagged()).isTrue();
    }
}
