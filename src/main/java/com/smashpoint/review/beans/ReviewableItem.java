package com.smashpoint.review.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ReviewableItem(
            Long orderItemId, String orderNumber, Long productId, String productSlug,
            String productName, String productImageUrl, String sku, String optionSummary,
            Instant deliveredAt, boolean reviewed
    ) {
    }
