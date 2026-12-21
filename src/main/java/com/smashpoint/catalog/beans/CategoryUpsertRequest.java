package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record CategoryUpsertRequest(
            @NotBlank(message = "Name is required") @Size(max = 120) String name,
            @Size(max = 120) String slug,
            @Size(max = 500) String tagline,
            @Size(max = 4000) String description,
            @Size(max = 500) String imageUrl,
            @Size(max = 40) String accentColor,
            @Min(0) @Max(28) Integer taxRate,
            @Size(max = 20) String hsnCode,
            @Min(0) @Max(365) Integer returnWindowDays,
            @Min(0) @Max(120) Integer warrantyMonths,
            @Size(max = 4000) String returnPolicy,
            @Size(max = 8000) String sizeChart,
            @Size(max = 200) String metaTitle,
            @Size(max = 500) String metaDescription,
            Boolean active,
            Integer displayOrder
    ) {
    }
