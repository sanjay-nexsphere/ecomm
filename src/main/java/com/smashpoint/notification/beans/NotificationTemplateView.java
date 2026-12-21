package com.smashpoint.notification.beans;

import java.time.Instant;
import java.util.List;

public record NotificationTemplateView(
        Long id,
        String type,
        String name,
        String description,
        String subject,
        String htmlBody,
        boolean active,
        List<String> variables,
        Instant createdAt,
        Instant updatedAt
) {
}
