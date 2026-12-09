package com.smartcampus.hostel.module.audit.service;

import com.smartcampus.hostel.module.audit.entity.AuditLog;
import com.smartcampus.hostel.module.audit.repository.AuditLogRepository;
import com.smartcampus.hostel.security.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(String module, String action, String entityType, Object entityId, String outcome, String details) {
        Long userId = null;
        String username = "SYSTEM";
        String role = "SYSTEM";

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails cud) {
            userId = cud.getId();
            username = cud.getUsername();
            role = cud.getPrimaryRole();
        } else if (auth != null && auth.isAuthenticated()) {
            username = auth.getName();
        }

        String ip = null;
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest req = attrs.getRequest();
            ip = req.getRemoteAddr();
        }

        AuditLog entry = AuditLog.builder()
                .actorUserId(userId)
                .actorUsername(username)
                .actorRole(role)
                .module(module)
                .action(action)
                .entityType(entityType)
                .entityId(entityId != null ? String.valueOf(entityId) : null)
                .outcome(outcome)
                .detailsJson(details)
                .ipAddress(ip)
                .build();

        auditLogRepository.save(entry);
    }

    public void logSuccess(String module, String action, String entityType, Object entityId, String details) {
        log(module, action, entityType, entityId, "SUCCESS", details);
    }

    public Page<AuditLog> search(String module, String action, String actor, Pageable pageable) {
        return auditLogRepository.searchLogs(
                (module == null || module.isBlank()) ? null : module,
                (action == null || action.isBlank()) ? null : action,
                (actor == null || actor.isBlank()) ? null : actor,
                pageable
        );
    }
}
