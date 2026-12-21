package com.smashpoint.notification.beans;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NotificationTemplateUpdateRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 300) String description,
        @NotBlank @Size(max = 250) String subject,
        @NotBlank @Size(max = 200000) String htmlBody,
        Boolean active
) {
}
