package com.smashpoint.marketing.beans;

import com.smashpoint.marketing.entities.Coupon;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record CouponApplication(Coupon coupon, long discount, boolean freeShipping, long eligibleSubtotal) {
    }
