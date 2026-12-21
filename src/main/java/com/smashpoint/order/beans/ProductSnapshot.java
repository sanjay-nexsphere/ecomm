package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ProductSnapshot(
            Long variantId, int quantity, long unitPrice, long mrp, long discountShare,
            long lineTotal, long taxableValue, long taxAmount, int taxRate
    ) {
    }
