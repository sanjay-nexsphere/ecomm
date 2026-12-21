package com.smashpoint.notification.service;

import java.util.Map;

/**
 * Sends transactional notifications. Emails are rendered from the active HTML template
 * stored in the database for the supplied notification type (see
 * {@link com.smashpoint.notification.entities.NotificationTypes}).
 */
public interface NotificationService {

    void sendEmail(String type, String recipient, Map<String, Object> variables,
                   String referenceType, String referenceId);

    void sms(String recipient, String body, String refType, String refId);

    void whatsapp(String recipient, String body, String refType, String refId);
}
