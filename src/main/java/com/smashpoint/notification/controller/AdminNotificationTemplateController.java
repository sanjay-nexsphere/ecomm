package com.smashpoint.notification.controller;

import com.smashpoint.notification.beans.NotificationTemplateSummary;
import com.smashpoint.notification.beans.NotificationTemplateUpdateRequest;
import com.smashpoint.notification.beans.NotificationTemplateView;
import com.smashpoint.notification.beans.TemplatePreviewRequest;
import com.smashpoint.notification.beans.TemplatePreviewView;
import com.smashpoint.notification.service.NotificationTemplateService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/notification-templates")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminNotificationTemplateController {

    private final NotificationTemplateService templateService;

    @GetMapping
    public ResponseEntity<List<NotificationTemplateSummary>> list() {
        return ResponseEntity.ok(templateService.list());
    }

    @GetMapping("/{type}")
    public ResponseEntity<NotificationTemplateView> get(@PathVariable String type) {
        return ResponseEntity.ok(templateService.get(type));
    }

    @PutMapping("/{type}")
    public ResponseEntity<NotificationTemplateView> update(@PathVariable String type,
                                                           @Valid @RequestBody NotificationTemplateUpdateRequest request) {
        return ResponseEntity.ok(templateService.update(type, request));
    }

    @PostMapping("/{type}/preview")
    public ResponseEntity<TemplatePreviewView> preview(@PathVariable String type,
                                                       @RequestBody(required = false) TemplatePreviewRequest request) {
        return ResponseEntity.ok(templateService.preview(type,
                request == null ? null : request.variables()));
    }
}
