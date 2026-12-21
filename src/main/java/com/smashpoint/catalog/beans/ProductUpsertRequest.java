package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ProductUpsertRequest(
            @NotBlank(message = "Product name is required") @Size(max = 200) String name,
            @Size(max = 220) String slug,
            @NotBlank(message = "Brand is required") @Size(max = 120) String brand,
            @NotNull(message = "Category is required") Long categoryId,
            @Size(max = 8000) String description,
            List<@Size(max = 300) String> highlights,
            List<@Size(max = 1000) String> images,
            List<@Size(max = 1000) String> videos,
            @Size(max = 1000) String primaryImageUrl,
            @Size(max = 80) String countryOfOrigin,
            @Size(max = 20) String hsnCode,
            @Min(0) @Max(28) Integer taxRateOverride,
            @Min(0) @Max(365) Integer returnWindowDaysOverride,
            @Min(0) @Max(120) Integer warrantyMonthsOverride,
            @Size(max = 60) String netQuantity,
            @Size(max = 300) String packagedBy,
            @Size(max = 300) String marketedBy,
            @Size(max = 250) String consumerCare,
            @Size(max = 500) String bisNote,
            Boolean bisCertified,
            Boolean active,
            Boolean featured,
            Boolean bestSeller,
            @Size(max = 200) String metaTitle,
            @Size(max = 500) String metaDescription,
            Map<String, String> attributes,
            @NotEmpty(message = "Add at least one variant") List<VariantUpsertRequest> variants
    ) {
    }
