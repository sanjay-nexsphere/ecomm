package com.smashpoint.inventory.beans;

import java.time.Instant;

public record AdjustmentRequest(
            @jakarta.validation.constraints.NotNull(message = "Variant is required") Long variantId,
            @jakarta.validation.constraints.NotNull(message = "Warehouse is required") Long warehouseId,
            @jakarta.validation.constraints.NotNull(message = "On-hand quantity is required")
            @jakarta.validation.constraints.Min(value = 0, message = "On-hand cannot be negative") Integer newOnHand,
            @jakarta.validation.constraints.Size(max = 300) String note
    ) {
    }
