package com.smashpoint.notification.service.impl;

import com.smashpoint.notification.service.NotificationTemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Ensures every notification type has a built-in HTML email template in the database on
 * startup. Existing rows (including administrator edits) are never overwritten, and this
 * runs independently of {@code app.seed.enabled}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationTemplateInitializer implements ApplicationRunner {

    private final NotificationTemplateService templateService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            templateService.seedDefaults();
        } catch (Exception ex) {
            log.error("Could not seed default notification templates: {}", ex.getMessage());
        }
    }
}
