package com.smashpoint.notification.entities;

import com.smashpoint.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Editable HTML email template keyed by notification type. The sending service looks up
 * the active row for a type and renders its subject and HTML body with the supplied data.
 */
@Entity
@Table(name = "notification_templates", uniqueConstraints = {
        @UniqueConstraint(name = "uk_notification_template_type", columnNames = "notification_type")
})
@Getter
@Setter
@NoArgsConstructor
public class NotificationTemplate extends BaseEntity {

    @Column(name = "notification_type", nullable = false, length = 60)
    private String type;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 300)
    private String description;

    @Column(nullable = false, length = 250)
    private String subject;

    @Column(nullable = false, columnDefinition = "mediumtext")
    private String htmlBody;

    @Column(nullable = false)
    private boolean active = true;
}
