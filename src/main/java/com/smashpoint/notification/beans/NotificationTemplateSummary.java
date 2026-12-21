package com.smashpoint.notification.beans;

import java.time.Instant;
import java.util.List;

public record NotificationTemplateSummary(
        Long id,
        String type,
        String name,
        String description,
        String subject,
        boolean active,
        List<String> variables,
        Instant updatedAt
) {
}
