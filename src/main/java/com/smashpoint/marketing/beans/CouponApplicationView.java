package com.smashpoint.marketing.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record CouponApplicationView(
            String code, String title, long discount, boolean freeShipping, String message
    ) {
    }
