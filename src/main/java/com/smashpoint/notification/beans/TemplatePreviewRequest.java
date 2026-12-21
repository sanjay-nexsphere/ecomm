package com.smashpoint.notification.beans;

import java.util.Map;

public record TemplatePreviewRequest(
        Map<String, Object> variables
) {
}
