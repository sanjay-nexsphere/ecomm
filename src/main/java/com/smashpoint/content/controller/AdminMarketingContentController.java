package com.smashpoint.content.controller;

import com.smashpoint.content.beans.*;
import com.smashpoint.content.beans.BannerRequest;
import com.smashpoint.content.beans.BannerView;
import com.smashpoint.content.beans.PageRequest;
import com.smashpoint.content.beans.PageView;
import com.smashpoint.content.entities.*;
import com.smashpoint.content.repository.*;
import com.smashpoint.content.service.*;
import com.smashpoint.content.service.ContentService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('MARKETING_MANAGER','SUPER_ADMIN')")
public class AdminMarketingContentController {

    private final ContentService contentService;

    @GetMapping("/banners")
    public ResponseEntity<List<BannerView>> banners() {
        return ResponseEntity.ok(contentService.adminBanners());
    }

    @PostMapping("/banners")
    public ResponseEntity<BannerView> createBanner(@Valid @RequestBody BannerRequest request) {
        return ResponseEntity.ok(contentService.createBanner(request));
    }

    @PutMapping("/banners/{id}")
    public ResponseEntity<BannerView> updateBanner(@PathVariable Long id,
                                               @Valid @RequestBody BannerRequest request) {
        return ResponseEntity.ok(contentService.updateBanner(id, request));
    }

    @DeleteMapping("/banners/{id}")
    public ResponseEntity<Map<String, String>> deleteBanner(@PathVariable Long id) {
        contentService.deleteBanner(id);
        return ResponseEntity.ok(Map.of("message", "Banner deleted."));
    }

    @GetMapping("/pages")
    public ResponseEntity<List<PageView>> pages() {
        return ResponseEntity.ok(contentService.adminPages());
    }

    @PostMapping("/pages")
    public ResponseEntity<PageView> createPage(@Valid @RequestBody PageRequest request) {
        return ResponseEntity.ok(contentService.createPage(request));
    }

    @PutMapping("/pages/{id}")
    public ResponseEntity<PageView> updatePage(@PathVariable Long id,
                                           @Valid @RequestBody PageRequest request) {
        return ResponseEntity.ok(contentService.updatePage(id, request));
    }

    @DeleteMapping("/pages/{id}")
    public ResponseEntity<Map<String, String>> deletePage(@PathVariable Long id) {
        contentService.deletePage(id);
        return ResponseEntity.ok(Map.of("message", "Page deleted."));
    }
}
