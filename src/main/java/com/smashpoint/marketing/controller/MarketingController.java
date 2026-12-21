package com.smashpoint.marketing.controller;

import com.smashpoint.marketing.beans.*;
import com.smashpoint.marketing.beans.CouponView;
import com.smashpoint.marketing.entities.*;
import com.smashpoint.marketing.repository.*;
import com.smashpoint.marketing.service.*;
import com.smashpoint.marketing.service.CouponService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MarketingController {

    private final CouponService couponService;

    @GetMapping("/coupons")
    public ResponseEntity<List<CouponView>> offers() {
        return ResponseEntity.ok(couponService.publicOffers());
    }
}
