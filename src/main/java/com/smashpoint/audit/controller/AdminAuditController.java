package com.smashpoint.audit.controller;

import com.smashpoint.audit.entities.*;
import com.smashpoint.audit.entities.AuditLog;
import com.smashpoint.audit.repository.*;
import com.smashpoint.audit.repository.AuditLogRepository;
import com.smashpoint.audit.service.*;
import com.smashpoint.common.PagedResponse;
import com.smashpoint.config.AppProperties;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.JoinPoint;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@RestController
@RequestMapping("/api/admin/audit")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminAuditController {

    private final AuditLogRepository auditLogRepository;

    @GetMapping
    public ResponseEntity<PagedResponse<AuditLog>> list(
            @RequestParam(required = false) Long actorId,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        int capped = Math.min(Math.max(size, 1), 100);
        PagedResponse<AuditLog> result = PagedResponse.of(auditLogRepository.search(actorId, entityType, q, from, to,
                PageRequest.of(Math.max(page, 0), capped, org.springframework.data.domain.Sort.by("createdAt").descending())));
        return ResponseEntity.ok(result);
    }
}
