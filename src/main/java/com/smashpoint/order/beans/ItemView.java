package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ItemView(
            Long id, Long productId, String productSlug, String name, String sku, String brand,
            String options, String imageUrl, int quantity, int activeQuantity, int cancelledQuantity,
            int returnedQuantity, long unitPrice, long mrp, long lineTotal, long taxRate,
            long taxAmount, String status, long refundedAmount, int returnableQuantity, boolean returnable
    ) {
    }
