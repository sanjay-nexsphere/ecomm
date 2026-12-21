package com.smashpoint.auth.controller;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.beans.RoleOption;
import com.smashpoint.auth.beans.StatusResponse;
import com.smashpoint.auth.beans.ToggleRequest;
import com.smashpoint.auth.beans.UpdateRolesRequest;
import com.smashpoint.auth.beans.UserDetail;
import com.smashpoint.auth.beans.UserRow;
import com.smashpoint.auth.entities.*;
import com.smashpoint.auth.entities.Role;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.service.*;
import com.smashpoint.auth.service.AdminUserService;
import com.smashpoint.common.PagedResponse;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN','CUSTOMER_SUPPORT')")
public class AdminUserController {

    private final AdminUserService adminUserService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public ResponseEntity<PagedResponse<UserRow>> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminUserService.search(q, role, enabled, page, size));
    }

    @GetMapping("/customers")
    public ResponseEntity<PagedResponse<UserRow>> customers(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminUserService.customers(q, page, size));
    }

    @GetMapping("/roles")
    public ResponseEntity<List<RoleOption>> roles() {
        return ResponseEntity.ok(adminUserService.roles());
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserDetail> detail(@PathVariable Long id) {
        return ResponseEntity.ok(adminUserService.detail(id));
    }

    @PutMapping("/{id}/roles")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<UserRow> updateRoles(@PathVariable Long id,
                                             @Valid @RequestBody UpdateRolesRequest request) {
        return ResponseEntity.ok(adminUserService.updateRoles(id, request, currentUserService.current()));
    }

    @PostMapping("/{id}/status")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<UserRow> status(@PathVariable Long id,
                                        @RequestBody ToggleRequest request) {
        return ResponseEntity.ok(adminUserService.setEnabled(id, request, currentUserService.current()));
    }

    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<StatusResponse> resetPassword(@PathVariable Long id) {
        return ResponseEntity.ok(adminUserService.resetPassword(id, currentUserService.current()));
    }
}
