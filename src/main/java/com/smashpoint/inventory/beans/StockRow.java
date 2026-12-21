package com.smashpoint.inventory.beans;

import java.time.Instant;

public record StockRow(
            Long inventoryId, Long variantId, String sku, String productName, String productSlug,
            String imageUrl, Long warehouseId, String warehouseName, int onHand, int reserved,
            int available, int lowStockThreshold, boolean lowStock
    ) {
    }
