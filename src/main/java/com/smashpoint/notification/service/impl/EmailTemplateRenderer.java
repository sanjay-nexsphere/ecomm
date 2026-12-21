package com.smashpoint.notification.service.impl;

import com.smashpoint.config.AppProperties;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.notification.beans.RenderedEmail;
import com.smashpoint.notification.entities.NotificationTemplate;
import java.time.Year;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Combines store-wide variables (store name, support details, URLs, year) with the
 * caller's variables and renders a template's subject and HTML body. Caller values are
 * plain text and are escaped by {@link TemplateRenderer}.
 */
@Component
@RequiredArgsConstructor
public class EmailTemplateRenderer {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final ContentService contentService;
    private final AppProperties appProperties;
    private final TemplateRenderer templateRenderer;

    public Map<String, Object> baseVariables() {
        StoreSettings settings = contentService.settings();
        Map<String, Object> vars = new LinkedHashMap<>();
        String storeName = firstNonBlank(settings.getStoreName(), "SmashPoint");
        String supportEmail = firstNonBlank(settings.getSupportEmail(), "support@smashpoint.in");
        vars.put("storeName", storeName);
        vars.put("legalName", firstNonBlank(settings.getLegalName(), storeName));
        vars.put("supportEmail", supportEmail);
        vars.put("supportPhone", firstNonBlank(settings.getSupportPhone(), ""));
        vars.put("whatsappNumber", firstNonBlank(settings.getWhatsappNumber(), ""));
        vars.put("grievanceOfficerName", firstNonBlank(settings.getGrievanceOfficerName(), "Grievance Officer"));
        vars.put("grievanceOfficerEmail", firstNonBlank(settings.getGrievanceOfficerEmail(), supportEmail));
        vars.put("grievanceOfficerPhone", firstNonBlank(settings.getGrievanceOfficerPhone(), ""));
        String storeUrl = firstNonBlank(trimTrailingSlash(appProperties.getFrontendUrl()),
                trimTrailingSlash(appProperties.getPublicUrl()));
        vars.put("storeUrl", storeUrl);
        vars.put("publicUrl", trimTrailingSlash(firstNonBlank(appProperties.getPublicUrl(), storeUrl)));
        vars.put("currentYear", Year.now(IST).getValue());
        vars.put("returnWindowDays", settings.getDefaultReturnWindowDays() > 0
                ? settings.getDefaultReturnWindowDays() : 7);
        vars.put("currency", firstNonBlank(settings.getCurrency(), "INR"));
        return vars;
    }

    public RenderOutcome render(NotificationTemplate template, Map<String, Object> variables, boolean keepMissing) {
        Map<String, Object> merged = new LinkedHashMap<>(baseVariables());
        if (variables != null) {
            variables.forEach((key, value) -> {
                if (key != null && !key.isBlank()) {
                    merged.put(key, value);
                }
            });
        }
        TemplateRenderer.RenderResult subject = templateRenderer.render(template.getSubject(), merged, false, keepMissing);
        TemplateRenderer.RenderResult body = templateRenderer.render(template.getHtmlBody(), merged, true, keepMissing);
        Set<String> missing = new LinkedHashSet<>();
        missing.addAll(subject.missingVariables());
        missing.addAll(body.missingVariables());
        return new RenderOutcome(new RenderedEmail(subject.text(), body.text()), List.copyOf(missing));
    }

    public record RenderOutcome(RenderedEmail email, List<String> missingVariables) {
    }

    private static String trimTrailingSlash(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    private static String firstNonBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }
}
