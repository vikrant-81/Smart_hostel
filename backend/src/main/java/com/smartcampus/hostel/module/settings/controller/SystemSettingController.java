package com.smartcampus.hostel.module.settings.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.module.settings.entity.SystemSetting;
import com.smartcampus.hostel.module.settings.service.SystemSettingService;
import com.smartcampus.hostel.security.CustomUserDetails;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SystemSettingController {

    private final SystemSettingService settingService;

    @GetMapping
    @PreAuthorize("hasAuthority('SETTINGS:MANAGE')")
    public ApiResponse<List<SystemSetting>> listAll() {
        return ApiResponse.ok(settingService.findAll());
    }

    @PutMapping("/{key}")
    @PreAuthorize("hasAuthority('SETTINGS:MANAGE')")
    public ApiResponse<SystemSetting> update(@PathVariable String key,
                                               @jakarta.validation.Valid @RequestBody UpdateSettingRequest req,
                                               @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Setting updated", settingService.updateSetting(key, req.getValue(), user.getId()));
    }

    @Data
    public static class UpdateSettingRequest {
        @NotBlank
        private String value;
    }
}
