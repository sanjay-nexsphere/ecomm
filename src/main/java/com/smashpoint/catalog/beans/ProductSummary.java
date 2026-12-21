package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ProductSummary(
            Long id, String slug, String name, String brand, String categorySlug, String categoryName,
            String accentColor, String primaryImageUrl, long minPrice, long maxPrice, long mrp,
            int discountPercent, BigDecimal avgRating, int reviewCount, int totalStock, boolean inStock,
            boolean featured, boolean bestSeller, boolean active, String countryOfOrigin,
            Long defaultVariantId, Map<String, String> defaultVariantOptions, int variantCount,
            Instant updatedAt
    ) {
    }
