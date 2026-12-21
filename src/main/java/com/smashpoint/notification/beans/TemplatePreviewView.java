package com.smashpoint.notification.beans;

import java.util.List;

public record TemplatePreviewView(
        String subject,
        String htmlBody,
        List<String> missingVariables
) {
}
