package com.smartcampus.hostel.module.auth.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.auth.dto.AuthDtos.*;
import com.smartcampus.hostel.module.auth.service.AuthService;
import com.smartcampus.hostel.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final AuditService auditService;

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("Signed in successfully", authService.login(request));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@AuthenticationPrincipal CustomUserDetails user) {
        if (user != null) {
            auditService.logSuccess("AUTH", "LOGOUT", "User", user.getId(), "{}");
        }
        return ApiResponse.ok("Signed out successfully", null);
    }

    @GetMapping("/me")
    public ApiResponse<UserSummary> me(@AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(authService.getCurrentUser(user.getId()));
    }

    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(@AuthenticationPrincipal CustomUserDetails user,
                                            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(user.getId(), request);
        return ApiResponse.ok("Password updated", null);
    }
}
