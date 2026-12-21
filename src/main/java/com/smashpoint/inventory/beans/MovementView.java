package com.smashpoint.inventory.beans;

import java.time.Instant;

public record MovementView(
            Long id, Long variantId, String sku, String productName, Long warehouseId, String warehouseName,
            String type, int quantity, int onHandAfter, int reservedAfter, String referenceType,
            String referenceId, String note, String actor, Instant createdAt
    ) {
    }
