package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record VariantView(
            Long id, String sku, Map<String, String> options, long mrp, long price, long basePrice,
            int discountPercent, long lowestPrice30Days, boolean lowestPriceIsCurrent,
            int availableStock, boolean inStock, boolean active, String imageUrl,
            Integer weightGrams, String barcode
    ) {
    }
