package com.smartcampus.hostel.module.auth.service;

import com.smartcampus.hostel.common.BusinessException;
import com.smartcampus.hostel.common.ResourceNotFoundException;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.auth.dto.AuthDtos.*;
import com.smartcampus.hostel.module.auth.entity.Permission;
import com.smartcampus.hostel.module.auth.entity.Role;
import com.smartcampus.hostel.module.auth.entity.User;
import com.smartcampus.hostel.module.auth.repository.PermissionRepository;
import com.smartcampus.hostel.module.auth.repository.RoleRepository;
import com.smartcampus.hostel.module.auth.repository.UserRepository;
import com.smartcampus.hostel.security.CustomUserDetails;
import com.smartcampus.hostel.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    @Transactional
    public LoginResponse login(LoginRequest req) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getUsername(), req.getPassword())
        );
        CustomUserDetails cud = (CustomUserDetails) auth.getPrincipal();
        User user = userRepository.findById(cud.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        String token = jwtService.generateToken(cud);
        auditService.logSuccess("AUTH", "LOGIN", "User", user.getId(), "{\"username\":\"" + user.getUsername() + "\"}");

        return LoginResponse.builder()
                .token(token)
                .user(toUserSummary(user))
                .dashboardRoute(resolveDashboardRoute(cud.getPrimaryRole()))
                .build();
    }

    public UserSummary getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toUserSummary(user);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Current password is incorrect", HttpStatus.BAD_REQUEST);
        }
        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);
        auditService.logSuccess("AUTH", "CHANGE_PASSWORD", "User", userId, "{}");
    }

    public Page<UserSummary> listUsers(String query, Pageable pageable) {
        return userRepository.searchUsers((query == null || query.isBlank()) ? null : query.trim(), pageable)
                .map(this::toUserSummary);
    }

    @Transactional
    public UserSummary createUser(CreateUserRequest req) {
        if (userRepository.existsByUsername(req.getUsername())) {
            throw new BusinessException("Username already exists", HttpStatus.CONFLICT);
        }
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new BusinessException("Email already exists", HttpStatus.CONFLICT);
        }
        Set<Role> roles = resolveRoles(req.getRoleCodes());
        User user = User.builder()
                .username(req.getUsername().trim())
                .email(req.getEmail().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .fullName(req.getFullName().trim())
                .phone(req.getPhone())
                .status("ACTIVE")
                .roles(roles)
                .build();
        User saved = userRepository.save(user);
        auditService.logSuccess("AUTH", "CREATE_USER", "User", saved.getId(), "{\"username\":\"" + saved.getUsername() + "\"}");
        return toUserSummary(saved);
    }

    @Transactional
    public UserSummary updateUser(Long id, UpdateUserRequest req) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setEmail(req.getEmail().trim().toLowerCase());
        user.setFullName(req.getFullName().trim());
        user.setPhone(req.getPhone());
        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            user.setStatus(req.getStatus().toUpperCase());
        }
        if (req.getRoleCodes() != null && !req.getRoleCodes().isEmpty()) {
            user.setRoles(resolveRoles(req.getRoleCodes()));
        }
        User saved = userRepository.save(user);
        auditService.logSuccess("AUTH", "UPDATE_USER", "User", saved.getId(), "{\"status\":\"" + saved.getStatus() + "\"}");
        return toUserSummary(saved);
    }

    public List<RoleDto> listRoles() {
        return roleRepository.findAll().stream()
                .map(r -> RoleDto.builder()
                        .id(r.getId())
                        .code(r.getCode())
                        .name(r.getName())
                        .description(r.getDescription())
                        .systemRole(r.isSystemRole())
                        .permissionCodes(r.getPermissions().stream().map(Permission::getCode).collect(Collectors.toCollection(TreeSet::new)))
                        .build())
                .toList();
    }

    public List<PermissionDto> listPermissions() {
        return permissionRepository.findAll().stream()
                .sorted(Comparator.comparing(Permission::getModule).thenComparing(Permission::getCode))
                .map(p -> PermissionDto.builder()
                        .id(p.getId())
                        .code(p.getCode())
                        .module(p.getModule())
                        .action(p.getAction())
                        .description(p.getDescription())
                        .build())
                .toList();
    }

    @Transactional
    public RoleDto updateRolePermissions(Long roleId, UpdateRolePermissionsRequest req) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found"));
        Set<Permission> perms = new HashSet<>();
        if (req.getPermissionCodes() != null) {
            for (String code : req.getPermissionCodes()) {
                Permission p = permissionRepository.findByCode(code)
                        .orElseThrow(() -> new ResourceNotFoundException("Permission not found: " + code));
                perms.add(p);
            }
        }
        role.setPermissions(perms);
        Role saved = roleRepository.save(role);
        auditService.logSuccess("AUTH", "UPDATE_ROLE_PERMISSIONS", "Role", role.getCode(),
                "{\"count\":" + perms.size() + "}");
        return RoleDto.builder()
                .id(saved.getId())
                .code(saved.getCode())
                .name(saved.getName())
                .description(saved.getDescription())
                .systemRole(saved.isSystemRole())
                .permissionCodes(saved.getPermissions().stream().map(Permission::getCode).collect(Collectors.toCollection(TreeSet::new)))
                .build();
    }

    private Set<Role> resolveRoles(Set<String> codes) {
        if (codes == null || codes.isEmpty()) {
            throw new BusinessException("At least one role must be assigned");
        }
        Set<Role> roles = new HashSet<>();
        for (String code : codes) {
            roles.add(roleRepository.findByCode(code)
                    .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + code)));
        }
        return roles;
    }

    public UserSummary toUserSummary(User user) {
        List<String> roleCodes = user.getRoles().stream().map(Role::getCode).sorted().toList();
        Set<String> permCodes = user.getRoles().stream()
                .flatMap(r -> r.getPermissions().stream())
                .map(Permission::getCode)
                .collect(Collectors.toCollection(TreeSet::new));
        return UserSummary.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .status(user.getStatus())
                .roles(roleCodes)
                .permissions(permCodes)
                .lastLoginAt(user.getLastLoginAt())
                .build();
    }

    public String resolveDashboardRoute(String primaryRole) {
        return switch (primaryRole) {
            case "RESIDENT" -> "/resident-hub";
            case "MESS_MANAGER" -> "/mess";
            case "MEDICAL_STAFF" -> "/medical";
            case "SECURITY_STAFF" -> "/outpasses";
            case "MAINTENANCE_STAFF" -> "/maintenance";
            case "SPORTS_GYM_STAFF" -> "/gym";
            case "INVENTORY_MANAGER" -> "/assets";
            case "FINANCE_STAFF" -> "/finance";
            default -> "/dashboard";
        };
    }
}
