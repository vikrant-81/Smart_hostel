package com.smartcampus.hostel.security;

import com.smartcampus.hostel.module.auth.entity.Permission;
import com.smartcampus.hostel.module.auth.entity.Role;
import com.smartcampus.hostel.module.auth.entity.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.*;
import java.util.stream.Collectors;

@Getter
public class CustomUserDetails implements UserDetails {

    private final Long id;
    private final String username;
    private final String email;
    private final String fullName;
    private final String password;
    private final boolean enabled;
    private final List<String> roleCodes;
    private final Set<String> permissionCodes;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomUserDetails(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.email = user.getEmail();
        this.fullName = user.getFullName();
        this.password = user.getPasswordHash();
        this.enabled = "ACTIVE".equalsIgnoreCase(user.getStatus());

        this.roleCodes = user.getRoles().stream()
                .map(Role::getCode)
                .sorted()
                .toList();

        this.permissionCodes = user.getRoles().stream()
                .flatMap(r -> r.getPermissions().stream())
                .map(Permission::getCode)
                .collect(Collectors.toSet());

        Set<GrantedAuthority> auths = new HashSet<>();
        for (String r : roleCodes) {
            auths.add(new SimpleGrantedAuthority("ROLE_" + r));
        }
        for (String p : permissionCodes) {
            auths.add(new SimpleGrantedAuthority(p));
        }
        this.authorities = Collections.unmodifiableSet(auths);
    }

    public String getPrimaryRole() {
        return roleCodes.isEmpty() ? "USER" : roleCodes.get(0);
    }

    public boolean hasRole(String code) {
        return roleCodes.contains(code);
    }

    public boolean hasPermission(String perm) {
        return permissionCodes.contains(perm);
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return enabled;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }
}
