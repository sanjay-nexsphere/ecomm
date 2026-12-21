package com.smashpoint.common;

import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/uploads")
@RequiredArgsConstructor
public class UploadController {

    private final StorageService storageService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','CATALOGUE_MANAGER','INVENTORY_STAFF','MARKETING_MANAGER')")
    public ResponseEntity<UploadResponse> upload(@RequestParam("file") MultipartFile file) {
        MediaKind kind = MediaKind.detect(file.getContentType(), file.getOriginalFilename());
        String key = storageService.store(file);
        String type = kind == null ? "file" : kind.name().toLowerCase(Locale.ROOT);
        return ResponseEntity.ok(new UploadResponse(key, storageService.url(key), type));
    }
}
