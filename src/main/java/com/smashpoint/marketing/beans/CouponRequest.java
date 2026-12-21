package com.smashpoint.marketing.beans;

import com.smashpoint.marketing.entities.Coupon;
import com.smashpoint.marketing.entities.DiscountType;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record CouponRequest(
            @NotBlank(message = "Coupon code is required")
            @Pattern(regexp = "^[A-Za-z0-9_-]{3,40}$", message = "Use 3–40 letters, digits, - or _")
            String code,
            @NotBlank(message = "Title is required") @Size(max = 140) String title,
            @Size(max = 500) String description,
            @NotNull DiscountType type,
            @Min(0) long value,
            @Min(0) long maxDiscount,
            @Min(0) long minOrderValue,
            Instant startsAt,
            Instant endsAt,
            Boolean active,
            @Min(0) Integer usageLimit,
            @Min(0) Integer perCustomerLimit,
            Boolean firstOrderOnly,
            Boolean publicOffer,
            List<Long> categoryIds,
            List<Long> productIds,
            @Size(max = 1000) String terms
    ) {
    }
