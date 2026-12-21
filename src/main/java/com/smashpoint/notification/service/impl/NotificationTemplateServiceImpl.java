package com.smashpoint.notification.service.impl;

import com.smashpoint.common.ApiException;
import com.smashpoint.notification.beans.NotificationTemplateSummary;
import com.smashpoint.notification.beans.NotificationTemplateUpdateRequest;
import com.smashpoint.notification.beans.NotificationTemplateView;
import com.smashpoint.notification.beans.TemplatePreviewView;
import com.smashpoint.notification.entities.NotificationTemplate;
import com.smashpoint.notification.entities.NotificationTypes;
import com.smashpoint.notification.repository.NotificationTemplateRepository;
import com.smashpoint.notification.service.NotificationTemplateDefaults;
import com.smashpoint.notification.service.NotificationTemplateService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationTemplateServiceImpl implements NotificationTemplateService {

    private final NotificationTemplateRepository templateRepository;
    private final EmailTemplateRenderer templateRenderer;
    private final TemplateRenderer renderer;

    @Override
    @Transactional(readOnly = true)
    public List<NotificationTemplateSummary> list() {
        return templateRepository.findAllByOrderByTypeAsc().stream()
                .map(this::summary)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationTemplateView get(String type) {
        return view(requireTemplate(type));
    }

    @Override
    @Transactional
    public NotificationTemplateView update(String type, NotificationTemplateUpdateRequest request) {
        NotificationTemplate template = requireTemplate(type);
        String subject = request.subject().trim();
        if (subject.contains("\n") || subject.contains("\r")) {
            throw ApiException.badRequest("Email subject must be a single line.");
        }
        template.setName(request.name().trim());
        template.setDescription(blankToNull(request.description()));
        template.setSubject(subject);
        template.setHtmlBody(request.htmlBody().trim());
        if (request.active() != null) {
            template.setActive(request.active());
        }
        return view(templateRepository.save(template));
    }

    @Override
    @Transactional(readOnly = true)
    public TemplatePreviewView preview(String type, Map<String, Object> variables) {
        NotificationTemplate template = requireTemplate(type);
        EmailTemplateRenderer.RenderOutcome rendered = templateRenderer.render(template, variables, true);
        return new TemplatePreviewView(rendered.email().subject(), rendered.email().htmlBody(),
                rendered.missingVariables());
    }

    @Override
    @Transactional
    public int seedDefaults() {
        int created = 0;
        for (NotificationTemplateDefaults.Definition definition : NotificationTemplateDefaults.all()) {
            String type = NotificationTypes.normalize(definition.type());
            if (templateRepository.existsByType(type)) {
                continue;
            }
            NotificationTemplate template = new NotificationTemplate();
            template.setType(type);
            template.setName(definition.name());
            template.setDescription(definition.description());
            template.setSubject(definition.subject());
            template.setHtmlBody(definition.htmlBody().trim());
            template.setActive(true);
            templateRepository.save(template);
            created++;
        }
        if (created > 0) {
            log.info("Seeded {} default notification email templates.", created);
        }
        return created;
    }

    private NotificationTemplate requireTemplate(String rawType) {
        String type = NotificationTypes.normalize(rawType);
        return templateRepository.findByType(type)
                .orElseThrow(() -> ApiException.notFound("Notification template not found for type " + type + "."));
    }

    private NotificationTemplateSummary summary(NotificationTemplate template) {
        return new NotificationTemplateSummary(template.getId(), template.getType(), template.getName(),
                template.getDescription(), template.getSubject(), template.isActive(), variables(template),
                template.getUpdatedAt());
    }

    private NotificationTemplateView view(NotificationTemplate template) {
        return new NotificationTemplateView(template.getId(), template.getType(), template.getName(),
                template.getDescription(), template.getSubject(), template.getHtmlBody(), template.isActive(),
                variables(template), template.getCreatedAt(), template.getUpdatedAt());
    }

    private List<String> variables(NotificationTemplate template) {
        Set<String> names = new TreeSet<>();
        names.addAll(renderer.placeholders(template.getSubject()));
        names.addAll(renderer.placeholders(template.getHtmlBody()));
        return List.copyOf(names);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
