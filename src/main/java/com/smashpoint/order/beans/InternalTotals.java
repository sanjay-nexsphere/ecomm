package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record InternalTotals(
            long subtotal, long discount, long shippingFee, long codFee, long taxIncluded, long total,
            String couponCode, String couponTitle, long couponDiscount, boolean freeShipping
    ) {
    }
