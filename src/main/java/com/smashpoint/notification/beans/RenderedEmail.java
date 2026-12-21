package com.smashpoint.notification.beans;

public record RenderedEmail(
        String subject,
        String htmlBody
) {
}
