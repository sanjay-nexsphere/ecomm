package com.smashpoint.notification.service;

import com.smashpoint.notification.beans.NotificationTemplateSummary;
import com.smashpoint.notification.beans.NotificationTemplateUpdateRequest;
import com.smashpoint.notification.beans.NotificationTemplateView;
import com.smashpoint.notification.beans.TemplatePreviewView;
import java.util.List;
import java.util.Map;

public interface NotificationTemplateService {

    List<NotificationTemplateSummary> list();

    NotificationTemplateView get(String type);

    NotificationTemplateView update(String type, NotificationTemplateUpdateRequest request);

    TemplatePreviewView preview(String type, Map<String, Object> variables);

    int seedDefaults();
}
