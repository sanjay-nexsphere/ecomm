package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record VariantUpsertRequest(
            Long id,
            @NotBlank(message = "SKU is required") @Size(max = 80) String sku,
            @NotNull @Min(1) Long mrp,
            @NotNull @Min(1) Long price,
            Integer weightGrams,
            @Size(max = 1000) String imageUrl,
            @Size(max = 80) String barcode,
            Boolean active,
            Map<String, String> options
    ) {
    }
