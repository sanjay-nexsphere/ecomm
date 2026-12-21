package com.smashpoint.wishlist.beans;

import java.time.Instant;
import java.util.List;

public record StockAlertView(
            Long id, Long variantId, String sku, Long productId, String productSlug, String productName,
            String imageUrl, String optionSummary, boolean inStock, boolean notified,
            String status, Instant createdAt, Instant notifiedAt
    ) {
    }
