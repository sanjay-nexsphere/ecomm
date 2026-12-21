package com.smashpoint.content.controller;

import com.smashpoint.content.beans.*;
import com.smashpoint.content.beans.PincodeRequest;
import com.smashpoint.content.beans.PincodeView;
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
@RequestMapping("/api/admin/pincodes")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('INVENTORY_STAFF','SUPER_ADMIN')")
public class AdminPincodeController {

    private final ContentService contentService;

    @GetMapping
    public ResponseEntity<List<PincodeView>> list() {
        return ResponseEntity.ok(contentService.pincodes());
    }

    @PostMapping
    public ResponseEntity<PincodeView> create(@Valid @RequestBody PincodeRequest request) {
        return ResponseEntity.ok(contentService.createPincode(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PincodeView> update(@PathVariable Long id,
                                          @Valid @RequestBody PincodeRequest request) {
        return ResponseEntity.ok(contentService.updatePincode(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable Long id) {
        contentService.deletePincode(id);
        return ResponseEntity.ok(Map.of("message", "PIN code removed."));
    }
}
