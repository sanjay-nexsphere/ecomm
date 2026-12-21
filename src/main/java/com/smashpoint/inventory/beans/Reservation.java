package com.smashpoint.inventory.beans;

import java.time.Instant;

public record Reservation(
            Long inventoryId, Long warehouseId, Long variantId, String sku, int quantity
    ) {
    }
