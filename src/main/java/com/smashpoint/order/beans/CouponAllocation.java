package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record CouponAllocation(Map<Long, Long> lineDiscounts, long discount, boolean freeShipping,
                                   String couponCode, String couponTitle) {
    }
