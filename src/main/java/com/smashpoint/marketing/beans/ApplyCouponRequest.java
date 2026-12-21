package com.smashpoint.marketing.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record ApplyCouponRequest(@NotBlank(message = "Enter a coupon code") String code) {
    }
