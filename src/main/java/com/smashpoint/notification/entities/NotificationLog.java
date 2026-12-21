package com.smashpoint.notification.entities;

import com.smashpoint.common.BaseEntity;
import com.smashpoint.notification.repository.*;
import com.smashpoint.notification.service.*;
import com.smashpoint.notification.service.impl.*;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "notification_logs", indexes = {
        @Index(name = "idx_notify_recipient", columnList = "recipient"),
        @Index(name = "idx_notify_created", columnList = "createdAt")
})
@Getter
@Setter
@NoArgsConstructor
public class NotificationLog extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationChannel channel;

    @Column(nullable = false, length = 180)
    private String recipient;

    @Column(length = 80)
    private String template;

    @Column(length = 250)
    private String subject;

    @Column(columnDefinition = "text", length = 4000)
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationStatus status;

    @Column(length = 500)
    private String error;

    private Instant sentAt;

    @Column(length = 40)
    private String referenceType;

    @Column(length = 80)
    private String referenceId;

}
