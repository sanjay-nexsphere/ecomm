package com.smashpoint.audit.service.impl;

import com.smashpoint.audit.controller.*;
import com.smashpoint.audit.entities.*;
import com.smashpoint.audit.entities.AuditLog;
import com.smashpoint.audit.repository.*;
import com.smashpoint.audit.repository.AuditLogRepository;
import com.smashpoint.audit.service.*;
import com.smashpoint.audit.service.AuditService;
import com.smashpoint.security.AuthUser;
import com.smashpoint.security.CurrentUserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;
    private final CurrentUserService currentUserService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String action, String entityType, String entityId, String details) {
        AuditLog log = new AuditLog();
        try {
            AuthUser user = currentUserService.currentOrNull();
            if (user != null && user.id() != null) {
                log.setActorId(user.id());
                log.setActorName(user.name());
                log.setActorRole(user.roles().stream().findFirst().map(Enum::name).orElse("STAFF"));
            }
        } catch (Exception ignored) {
            // Action provenance is still captured below.
        }
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            log.setPath(request.getRequestURI());
            log.setHttpMethod(request.getMethod());
            log.setIpAddress(request.getRemoteAddr());
            String ua = request.getHeader("User-Agent");
            log.setUserAgent(ua != null && ua.length() > 500 ? ua.substring(0, 500) : ua);
        }
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details != null && details.length() > 4000 ? details.substring(0, 4000) : details);
        auditLogRepository.save(log);
    }
}
