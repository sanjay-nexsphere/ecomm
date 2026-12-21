package com.smashpoint.content.controller;

import com.smashpoint.content.beans.*;
import com.smashpoint.content.beans.SettingsUpdateRequest;
import com.smashpoint.content.beans.SettingsView;
import com.smashpoint.content.entities.*;
import com.smashpoint.content.repository.*;
import com.smashpoint.content.service.*;
import com.smashpoint.content.service.ContentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/settings")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminSettingsController {

    private final ContentService contentService;

    @GetMapping
    public ResponseEntity<SettingsView> settings() {
        return ResponseEntity.ok(contentService.settingsView());
    }

    @PutMapping
    public ResponseEntity<SettingsView> update(@Valid @RequestBody SettingsUpdateRequest request) {
        return ResponseEntity.ok(contentService.updateSettings(request));
    }
}
