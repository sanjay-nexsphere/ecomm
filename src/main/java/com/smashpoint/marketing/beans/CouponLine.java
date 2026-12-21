package com.smashpoint.marketing.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record CouponLine(Long productId, Long categoryId, long lineTotal) {
    }
