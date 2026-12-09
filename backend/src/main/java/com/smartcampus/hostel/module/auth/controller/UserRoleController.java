package com.smartcampus.hostel.module.auth.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.common.PageResponse;
import com.smartcampus.hostel.module.auth.dto.AuthDtos.*;
import com.smartcampus.hostel.module.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class UserRoleController {

    private final AuthService authService;

    @GetMapping("/api/users")
    @PreAuthorize("hasAuthority('USER:MANAGE')")
    public ApiResponse<PageResponse<UserSummary>> listUsers(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(PageResponse.from(
                authService.listUsers(q, PageRequest.of(page, size, Sort.by("id").descending()))));
    }

    @PostMapping("/api/users")
    @PreAuthorize("hasAuthority('USER:MANAGE')")
    public ApiResponse<UserSummary> createUser(@Valid @RequestBody CreateUserRequest req) {
        return ApiResponse.ok("User created", authService.createUser(req));
    }

    @PutMapping("/api/users/{id}")
    @PreAuthorize("hasAuthority('USER:MANAGE')")
    public ApiResponse<UserSummary> updateUser(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest req) {
        return ApiResponse.ok("User updated", authService.updateUser(id, req));
    }

    @GetMapping("/api/roles")
    @PreAuthorize("hasAnyAuthority('ROLE:MANAGE', 'USER:MANAGE')")
    public ApiResponse<List<RoleDto>> listRoles() {
        return ApiResponse.ok(authService.listRoles());
    }

    @GetMapping("/api/roles/permissions")
    @PreAuthorize("hasAnyAuthority('ROLE:MANAGE', 'USER:MANAGE')")
    public ApiResponse<List<PermissionDto>> listPermissions() {
        return ApiResponse.ok(authService.listPermissions());
    }

    @PutMapping("/api/roles/{roleId}/permissions")
    @PreAuthorize("hasAuthority('ROLE:MANAGE')")
    public ApiResponse<RoleDto> updateRolePermissions(@PathVariable Long roleId,
                                                      @RequestBody UpdateRolePermissionsRequest req) {
        return ApiResponse.ok("Role permissions updated", authService.updateRolePermissions(roleId, req));
    }
}
