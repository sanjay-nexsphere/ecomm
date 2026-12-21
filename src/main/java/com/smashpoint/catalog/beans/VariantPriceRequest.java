package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record VariantPriceRequest(
            @NotNull @Min(1) Long price,
            @NotNull @Min(1) Long mrp,
            @Size(max = 300) String reason
    ) {
    }
