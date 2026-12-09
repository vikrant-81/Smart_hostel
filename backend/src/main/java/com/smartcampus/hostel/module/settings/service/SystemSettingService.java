package com.smartcampus.hostel.module.settings.service;

import com.smartcampus.hostel.common.ResourceNotFoundException;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.settings.entity.SystemSetting;
import com.smartcampus.hostel.module.settings.repository.SystemSettingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SystemSettingService {

    private final SystemSettingRepository settingRepository;
    private final AuditService auditService;

    public List<SystemSetting> findAll() {
        return settingRepository.findAll();
    }

    public String getString(String key, String defaultVal) {
        return settingRepository.findBySettingKey(key)
                .map(SystemSetting::getSettingValue)
                .orElse(defaultVal);
    }

    public boolean getBoolean(String key, boolean defaultVal) {
        return settingRepository.findBySettingKey(key)
                .map(s -> Boolean.parseBoolean(s.getSettingValue()))
                .orElse(defaultVal);
    }

    public int getInt(String key, int defaultVal) {
        return settingRepository.findBySettingKey(key)
                .map(s -> Integer.parseInt(s.getSettingValue()))
                .orElse(defaultVal);
    }

    public double getDouble(String key, double defaultVal) {
        return settingRepository.findBySettingKey(key)
                .map(s -> Double.parseDouble(s.getSettingValue()))
                .orElse(defaultVal);
    }

    @Transactional
    public SystemSetting updateSetting(String key, String value, Long userId) {
        SystemSetting setting = settingRepository.findBySettingKey(key)
                .orElseThrow(() -> new ResourceNotFoundException("Setting not found: " + key));
        String oldVal = setting.getSettingValue();
        setting.setSettingValue(value);
        setting.setUpdatedBy(userId);
        setting.setUpdatedAt(Instant.now());
        SystemSetting saved = settingRepository.save(setting);
        auditService.logSuccess("SETTINGS", "UPDATE_SETTING", "SystemSetting", key,
                "{\"old\":\"" + oldVal + "\",\"new\":\"" + value + "\"}");
        return saved;
    }
}
