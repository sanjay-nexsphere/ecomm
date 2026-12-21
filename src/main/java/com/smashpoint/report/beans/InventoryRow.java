package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record InventoryRow(
            Long variantId, String sku, String productName, String warehouse, int onHand, int reserved,
            int available, int threshold, boolean low, long retailValue
    ) {
    }
