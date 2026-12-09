package com.smartcampus.hostel.module.settings.repository;

import com.smartcampus.hostel.module.settings.entity.SystemSetting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SystemSettingRepository extends JpaRepository<SystemSetting, Long> {
    Optional<SystemSetting> findBySettingKey(String settingKey);
    List<SystemSetting> findByCategoryOrderBySettingKeyAsc(String category);
}
