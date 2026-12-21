package com.smashpoint.audit.service;

import com.smashpoint.audit.controller.*;
import com.smashpoint.audit.entities.*;
import com.smashpoint.audit.entities.AuditLog;
import com.smashpoint.audit.repository.*;
import com.smashpoint.audit.repository.AuditLogRepository;
import com.smashpoint.security.AuthUser;
import com.smashpoint.security.CurrentUserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public interface AuditService {

    public void record(String action, String entityType, String entityId, String details);
}
