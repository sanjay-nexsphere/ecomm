package com.smashpoint.notification.service;

import com.smashpoint.notification.entities.NotificationChannel;

/**
 * Vendor-neutral outbound messaging boundary. Email is delivered as HTML (SMTP when
 * {@code app.mail.host} is configured, console fallback otherwise); SMS and WhatsApp
 * remain console-logged until a gateway is added.
 */
public interface NotificationSender {
    void send(NotificationChannel channel, String recipient, String subject, String body);

    default void sendHtmlEmail(String recipient, String subject, String htmlBody) {
        send(NotificationChannel.EMAIL, recipient, subject, htmlBody);
    }
}
