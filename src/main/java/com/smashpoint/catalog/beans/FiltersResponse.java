package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record FiltersResponse(
            Long categoryId, String categorySlug, String categoryName,
            List<FilterFacet> filters, List<String> brands, List<FilterOption> origins,
            PriceRange priceRange, long productCount
    ) {
    }
