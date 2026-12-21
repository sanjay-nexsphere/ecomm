package com.smashpoint.content.controller;

import com.smashpoint.content.beans.*;
import com.smashpoint.content.beans.BannerView;
import com.smashpoint.content.beans.PageSummary;
import com.smashpoint.content.beans.PageView;
import com.smashpoint.content.beans.PublicSettings;
import com.smashpoint.content.beans.ServiceabilityResponse;
import com.smashpoint.content.entities.*;
import com.smashpoint.content.repository.*;
import com.smashpoint.content.service.*;
import com.smashpoint.content.service.ContentService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PublicContentController {

    private final ContentService contentService;

    @GetMapping("/settings/public")
    public ResponseEntity<PublicSettings> settings() {
        return ResponseEntity.ok(contentService.publicSettings());
    }

    @GetMapping("/pages")
    public ResponseEntity<List<PageSummary>> pages() {
        return ResponseEntity.ok(contentService.pages());
    }

    @GetMapping("/pages/{slug}")
    public ResponseEntity<PageView> page(@PathVariable String slug) {
        return ResponseEntity.ok(contentService.page(slug));
    }

    @GetMapping("/banners")
    public ResponseEntity<List<BannerView>> banners() {
        return ResponseEntity.ok(contentService.activeBanners());
    }

    @GetMapping("/serviceability/{pincode}")
    public ResponseEntity<ServiceabilityResponse> serviceability(@PathVariable String pincode) {
        return ResponseEntity.ok(contentService.serviceability(pincode));
    }
}
