package com.smashpoint.audit.entities;

import com.smashpoint.audit.controller.*;
import com.smashpoint.audit.repository.*;
import com.smashpoint.audit.service.*;
import com.smashpoint.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_actor", columnList = "actorId"),
        @Index(name = "idx_audit_created", columnList = "createdAt")
})
@Getter
@Setter
@NoArgsConstructor
public class AuditLog extends BaseEntity {

    private Long actorId;

    @Column(length = 120)
    private String actorName;

    @Column(length = 60)
    private String actorRole;

    @Column(nullable = false, length = 120)
    private String action;

    @Column(length = 80)
    private String entityType;

    @Column(length = 120)
    private String entityId;

    @Column(length = 300)
    private String path;

    @Column(length = 20)
    private String httpMethod;

    @Column(length = 60)
    private String ipAddress;

    @Column(length = 500)
    private String userAgent;

    @Column(columnDefinition = "text", length = 4000)
    private String details;
}
