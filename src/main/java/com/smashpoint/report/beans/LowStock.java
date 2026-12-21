package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record LowStock(
            Long variantId, String sku, String productName, String warehouse, int available,
            int onHand, int threshold
    ) {
    }
