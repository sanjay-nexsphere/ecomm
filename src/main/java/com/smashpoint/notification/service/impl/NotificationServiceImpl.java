package com.smashpoint.notification.service.impl;

import com.smashpoint.notification.entities.NotificationChannel;
import com.smashpoint.notification.entities.NotificationLog;
import com.smashpoint.notification.entities.NotificationStatus;
import com.smashpoint.notification.entities.NotificationTemplate;
import com.smashpoint.notification.entities.NotificationTypes;
import com.smashpoint.notification.repository.NotificationLogRepository;
import com.smashpoint.notification.repository.NotificationTemplateRepository;
import com.smashpoint.notification.service.NotificationSender;
import com.smashpoint.notification.service.NotificationService;
import java.time.Instant;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private static final int MAX_SUBJECT_LENGTH = 250;
    private static final int MAX_BODY_LENGTH = 50_000;
    private static final int MAX_ERROR_LENGTH = 500;

    private final NotificationSender sender;
    private final NotificationLogRepository logRepository;
    private final NotificationTemplateRepository templateRepository;
    private final EmailTemplateRenderer templateRenderer;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendEmail(String type, String recipient, Map<String, Object> variables,
                          String referenceType, String referenceId) {
        if (recipient == null || recipient.isBlank()) {
            return;
        }
        String normalizedType;
        try {
            normalizedType = NotificationTypes.normalize(type);
        } catch (IllegalArgumentException ex) {
            log.warn("Email notification skipped for {}: {}", recipient, ex.getMessage());
            return;
        }
        String to = recipient.trim();
        NotificationLog entry = new NotificationLog();
        entry.setChannel(NotificationChannel.EMAIL);
        entry.setRecipient(truncate(to, 180));
        entry.setTemplate(truncate(normalizedType, 80));
        entry.setReferenceType(referenceType);
        entry.setReferenceId(referenceId);

        NotificationTemplate template = templateRepository.findByTypeAndActiveTrue(normalizedType).orElse(null);
        if (template == null) {
            entry.setSubject("Notification template unavailable");
            entry.setStatus(NotificationStatus.FAILED);
            entry.setError("No active email template for type " + normalizedType + ".");
            logRepository.save(entry);
            log.warn("Email notification type {} skipped for {}: no active template", normalizedType, to);
            return;
        }

        EmailTemplateRenderer.RenderOutcome rendered =
                templateRenderer.render(template, variables, false);
        String subject = truncate(rendered.email().subject().replaceAll("[\\r\\n]+", " ").trim(),
                MAX_SUBJECT_LENGTH);
        String htmlBody = rendered.email().htmlBody();
        entry.setSubject(subject);
        entry.setBody(truncate(htmlBody, MAX_BODY_LENGTH));
        if (!rendered.missingVariables().isEmpty()) {
            log.warn("Email template {} rendered with missing variables: {}", normalizedType,
                    rendered.missingVariables());
        }
        try {
            sender.sendHtmlEmail(to, subject, htmlBody);
            entry.setStatus(NotificationStatus.SENT);
            entry.setSentAt(Instant.now());
        } catch (Exception ex) {
            entry.setStatus(NotificationStatus.FAILED);
            String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
            entry.setError(truncate(message, MAX_ERROR_LENGTH));
            log.warn("Email notification {} failed for {}: {}", normalizedType, to, message);
        }
        logRepository.save(entry);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sms(String recipient, String body, String refType, String refId) {
        sendPlain(NotificationChannel.SMS, recipient, "SmashPoint", body, refType, refId);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void whatsapp(String recipient, String body, String refType, String refId) {
        sendPlain(NotificationChannel.WHATSAPP, recipient, "SmashPoint", body, refType, refId);
    }

    private void sendPlain(NotificationChannel channel, String recipient, String subject, String body,
                           String referenceType, String referenceId) {
        if (recipient == null || recipient.isBlank()) {
            return;
        }
        NotificationLog entry = new NotificationLog();
        entry.setChannel(channel);
        entry.setRecipient(truncate(recipient.trim(), 180));
        entry.setSubject(subject);
        entry.setBody(truncate(body, MAX_BODY_LENGTH));
        entry.setReferenceType(referenceType);
        entry.setReferenceId(referenceId);
        try {
            sender.send(channel, recipient.trim(), subject, body);
            entry.setStatus(NotificationStatus.SENT);
            entry.setSentAt(Instant.now());
        } catch (Exception ex) {
            entry.setStatus(NotificationStatus.FAILED);
            String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
            entry.setError(truncate(message, MAX_ERROR_LENGTH));
            log.warn("Notification failed for {} via {}: {}", recipient, channel, message);
        }
        logRepository.save(entry);
    }

    private static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
