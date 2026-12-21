package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ProductQuery(
            String category, String q, List<String> brands, List<String> origins,
            Long minPrice, Long maxPrice, Map<String, List<String>> attributes,
            String sort, boolean inStockOnly, int page, int size, boolean includeInactive
    ) {
    }
