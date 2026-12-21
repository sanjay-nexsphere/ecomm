package com.smashpoint.returns.controller;

import com.smashpoint.common.PagedResponse;
import com.smashpoint.returns.beans.*;
import com.smashpoint.returns.beans.ReturnDecisionRequest;
import com.smashpoint.returns.beans.ReturnRejectRequest;
import com.smashpoint.returns.beans.ReturnView;
import com.smashpoint.returns.entities.*;
import com.smashpoint.returns.entities.ReturnStatus;
import com.smashpoint.returns.repository.*;
import com.smashpoint.returns.service.*;
import com.smashpoint.returns.service.ReturnService;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/returns")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('SUPER_ADMIN','CUSTOMER_SUPPORT','FINANCE','INVENTORY_STAFF')")
public class AdminReturnController {

    private final ReturnService returnService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public ResponseEntity<PagedResponse<ReturnView>> search(
            @RequestParam(required = false) ReturnStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(returnService.adminSearch(status, q, page, size));
    }

    @GetMapping("/{returnNumber}")
    public ResponseEntity<ReturnView> detail(@PathVariable String returnNumber) {
        return ResponseEntity.ok(returnService.adminReturn(returnNumber));
    }

    @PostMapping("/{returnNumber}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','CUSTOMER_SUPPORT')")
    public ResponseEntity<ReturnView> approve(@PathVariable String returnNumber,
                                         @Valid @RequestBody(required = false)
                                         ReturnDecisionRequest request) {
        return ResponseEntity.ok(returnService.approve(returnNumber, request, actor()));
    }

    @PostMapping("/{returnNumber}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','CUSTOMER_SUPPORT')")
    public ResponseEntity<ReturnView> reject(@PathVariable String returnNumber,
                                        @Valid @RequestBody ReturnRejectRequest request) {
        return ResponseEntity.ok(returnService.reject(returnNumber, request, actor()));
    }

    @PostMapping("/{returnNumber}/receive")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','CUSTOMER_SUPPORT','INVENTORY_STAFF')")
    public ResponseEntity<ReturnView> receive(@PathVariable String returnNumber,
                                         @Valid @RequestBody(required = false)
                                         ReturnDecisionRequest request) {
        return ResponseEntity.ok(returnService.receive(returnNumber, request, actor()));
    }

    @PostMapping("/{returnNumber}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','CUSTOMER_SUPPORT','FINANCE')")
    public ResponseEntity<ReturnView> complete(@PathVariable String returnNumber,
                                          @Valid @RequestBody(required = false)
                                          ReturnDecisionRequest request) {
        return ResponseEntity.ok(returnService.complete(returnNumber, request, actor()));
    }

    private String actor() {
        return currentUserService.current().name();
    }
}
