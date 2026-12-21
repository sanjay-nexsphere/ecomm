package com.smashpoint.notification.service.impl;

import com.smashpoint.config.AppProperties;
import com.smashpoint.config.MailProperties;
import com.smashpoint.notification.entities.NotificationChannel;
import com.smashpoint.notification.service.NotificationSender;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * Sends HTML emails over SMTP when mail is enabled and a host is configured. When no
 * SMTP host is configured, rendered emails are logged to the console so local and demo
 * flows still work without an external mail account. SMS and WhatsApp are logged only.
 */
@Component
@Slf4j
public class SmtpNotificationSender implements NotificationSender {

    private final MailProperties mail;
    private final JavaMailSenderImpl mailSender;

    public SmtpNotificationSender(AppProperties appProperties) {
        this.mail = appProperties.getMail() == null ? new MailProperties() : appProperties.getMail();
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(trim(mail.getHost()));
        sender.setPort(mail.getPort() > 0 ? mail.getPort() : 587);
        boolean hasUsername = hasText(mail.getUsername());
        if (hasUsername) {
            sender.setUsername(mail.getUsername().trim());
        }
        if (mail.getPassword() != null && !mail.getPassword().isEmpty()) {
            sender.setPassword(mail.getPassword());
        }
        sender.setDefaultEncoding(StandardCharsets.UTF_8.name());
        long timeout = mail.getTimeoutMs() > 0 ? mail.getTimeoutMs() : 10_000;
        Properties props = sender.getJavaMailProperties();
        props.put("mail.smtp.auth", String.valueOf(hasUsername));
        props.put("mail.smtp.starttls.enable", String.valueOf(mail.isStarttls() && !mail.isSsl()));
        props.put("mail.smtp.ssl.enable", String.valueOf(mail.isSsl()));
        props.put("mail.smtp.connectiontimeout", String.valueOf(timeout));
        props.put("mail.smtp.timeout", String.valueOf(timeout));
        props.put("mail.smtp.writetimeout", String.valueOf(timeout));
        this.mailSender = sender;
    }

    @Override
    public void send(NotificationChannel channel, String recipient, String subject, String body) {
        if (channel == NotificationChannel.EMAIL) {
            sendHtmlEmail(recipient, subject, body);
            return;
        }
        log.info("[{}] to={} body={}", channel, recipient, body);
    }

    @Override
    public void sendHtmlEmail(String recipient, String subject, String htmlBody) {
        String cleanSubject = sanitizeSubject(subject);
        if (!isConfigured()) {
            log.info("[EMAIL:console] to={} subject={} html={}", recipient, cleanSubject,
                    htmlBody == null ? "" : htmlBody);
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(firstNonBlank(mail.getFrom(), "no-reply@smashpoint.in"),
                    firstNonBlank(mail.getFromName(), "SmashPoint"));
            helper.setTo(recipient);
            helper.setSubject(cleanSubject);
            helper.setText(htmlBody == null ? "" : htmlBody, true);
            mailSender.send(message);
            log.info("[EMAIL:smtp] to={} subject={}", recipient, cleanSubject);
        } catch (Exception ex) {
            throw new IllegalStateException("Email delivery failed: " + ex.getMessage(), ex);
        }
    }

    public boolean isConfigured() {
        return mail.isEnabled() && hasText(mail.getHost());
    }

    private static String sanitizeSubject(String subject) {
        if (subject == null) {
            return "";
        }
        return subject.replaceAll("[\\r\\n]+", " ").trim();
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String firstNonBlank(String value, String fallback) {
        return hasText(value) ? value.trim() : fallback;
    }
}
