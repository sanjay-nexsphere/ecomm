package com.smashpoint.audit.aspect;

import com.smashpoint.audit.controller.*;
import com.smashpoint.audit.entities.*;
import com.smashpoint.audit.repository.*;
import com.smashpoint.audit.service.*;
import com.smashpoint.audit.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.JoinPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminAuditAspect {

    private final AuditService auditService;
    private static final Set<String> MUTATING = Set.of("POST", "PUT", "PATCH", "DELETE");

    @AfterReturning("execution(* com.smashpoint..*Admin*Controller.*(..))")
    public void afterAdminAction(JoinPoint joinPoint) {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return;
        }
        HttpServletRequest request = attributes.getRequest();
        if (!MUTATING.contains(request.getMethod())) {
            return;
        }
        String controller = joinPoint.getTarget().getClass().getSimpleName()
                .replace("Admin", "").replace("Controller", "");
        String method = joinPoint.getSignature().getName();
        String action = controller + "." + method;
        StringBuilder details = new StringBuilder();
        details.append(request.getMethod()).append(' ').append(request.getRequestURI());
        if (request.getQueryString() != null) {
            details.append('?').append(request.getQueryString());
        }
        try {
            for (Object arg : joinPoint.getArgs()) {
                if (arg instanceof Number || arg instanceof String || arg instanceof Boolean) {
                    details.append(" | ").append(arg);
                }
            }
        } catch (Exception ignored) {
        }
        try {
            auditService.record(action, controller, null, details.toString());
        } catch (Exception ex) {
            log.warn("Could not write audit entry for {}: {}", action, ex.getMessage());
        }
    }
}
