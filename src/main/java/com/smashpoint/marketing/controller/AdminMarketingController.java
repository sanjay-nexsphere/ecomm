package com.smashpoint.marketing.controller;

import com.smashpoint.marketing.beans.*;
import com.smashpoint.marketing.beans.CouponRequest;
import com.smashpoint.marketing.beans.CouponView;
import com.smashpoint.marketing.entities.*;
import com.smashpoint.marketing.repository.*;
import com.smashpoint.marketing.service.*;
import com.smashpoint.marketing.service.CouponService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/coupons")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('MARKETING_MANAGER','SUPER_ADMIN','FINANCE')")
class AdminMarketingController {

    private final CouponService couponService;

    @GetMapping
    public ResponseEntity<List<CouponView>> list() {
        return ResponseEntity.ok(couponService.adminCoupons());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('MARKETING_MANAGER','SUPER_ADMIN')")
    public ResponseEntity<CouponView> create(@Valid @RequestBody CouponRequest request) {
        return ResponseEntity.ok(couponService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('MARKETING_MANAGER','SUPER_ADMIN')")
    public ResponseEntity<CouponView> update(@PathVariable Long id,
                                           @Valid @RequestBody CouponRequest request) {
        return ResponseEntity.ok(couponService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('MARKETING_MANAGER','SUPER_ADMIN')")
    public ResponseEntity<Map<String, String>> deactivate(@PathVariable Long id) {
        couponService.deactivate(id);
        return ResponseEntity.ok(Map.of("message", "Coupon deactivated."));
    }
}
