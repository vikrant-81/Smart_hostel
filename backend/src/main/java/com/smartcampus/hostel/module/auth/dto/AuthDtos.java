package com.smartcampus.hostel.module.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public class AuthDtos {

    @Data
    public static class LoginRequest {
        @NotBlank(message = "Username or email is required")
        private String username;
        @NotBlank(message = "Password is required")
        private String password;
    }

    @Data
    @Builder
    public static class LoginResponse {
        private String token;
        private UserSummary user;
        private String dashboardRoute;
    }

    @Data
    @Builder
    public static class UserSummary {
        private Long id;
        private String username;
        private String email;
        private String fullName;
        private String phone;
        private String status;
        private List<String> roles;
        private Set<String> permissions;
        private Instant lastLoginAt;
    }

    @Data
    public static class ChangePasswordRequest {
        @NotBlank
        private String currentPassword;
        @NotBlank
        @Size(min = 6, max = 100)
        private String newPassword;
    }

    @Data
    public static class CreateUserRequest {
        @NotBlank @Size(min = 3, max = 80)
        private String username;
        @NotBlank @Email
        private String email;
        @NotBlank @Size(min = 6, max = 100)
        private String password;
        @NotBlank @Size(max = 150)
        private String fullName;
        private String phone;
        private Set<String> roleCodes;
    }

    @Data
    public static class UpdateUserRequest {
        @NotBlank @Email
        private String email;
        @NotBlank @Size(max = 150)
        private String fullName;
        private String phone;
        private String status;
        private Set<String> roleCodes;
    }

    @Data
    @Builder
    public static class RoleDto {
        private Long id;
        private String code;
        private String name;
        private String description;
        private boolean systemRole;
        private Set<String> permissionCodes;
    }

    @Data
    public static class UpdateRolePermissionsRequest {
        private Set<String> permissionCodes;
    }

    @Data
    @Builder
    public static class PermissionDto {
        private Long id;
        private String code;
        private String module;
        private String action;
        private String description;
    }
}
