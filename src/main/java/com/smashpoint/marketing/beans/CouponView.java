package com.smashpoint.marketing.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record CouponView(
            Long id, String code, String title, String description, String type, long value,
            long maxDiscount, long minOrderValue, Instant startsAt, Instant endsAt, boolean active,
            Integer usageLimit, int usageCount, Integer perCustomerLimit, boolean firstOrderOnly,
            boolean publicOffer, boolean freeShipping, List<Long> categoryIds, List<Long> productIds,
            String terms, Instant createdAt
    ) {
    }
