package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record QuoteItem(
            Long variantId, Long productId, String name, String sku, String imageUrl,
            int quantity, long unitPrice, long mrp, long lineTotal, int taxRate
    ) {
    }
