package com.smashpoint.audit.repository;

import com.smashpoint.audit.controller.*;
import com.smashpoint.audit.entities.*;
import com.smashpoint.audit.entities.AuditLog;
import com.smashpoint.audit.service.*;
import java.time.Instant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("select a from AuditLog a where (:actorId is null or a.actorId = :actorId) " +
            "and (:entityType is null or lower(a.entityType) like lower(concat('%', :entityType, '%'))) " +
            "and (:from is null or a.createdAt >= :from) and (:to is null or a.createdAt <= :to) " +
            "and (:q is null or lower(a.action) like lower(concat('%', :q, '%')) " +
            "or lower(a.actorName) like lower(concat('%', :q, '%')) " +
            "or lower(a.entityId) like lower(concat('%', :q, '%')) " +
            "or lower(a.path) like lower(concat('%', :q, '%')) " +
            "or lower(a.details) like lower(concat('%', :q, '%')))")
    Page<AuditLog> search(@Param("actorId") Long actorId, @Param("entityType") String entityType,
                          @Param("q") String q, @Param("from") Instant from, @Param("to") Instant to,
                          Pageable pageable);
}
