package com.smashpoint.catalog.beans;

import com.smashpoint.catalog.entities.AttributeDefinition;
import com.smashpoint.catalog.entities.AttributeScope;
import com.smashpoint.catalog.entities.AttributeType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AttributeUpsertRequest(
            @NotBlank(message = "Key is required") @Pattern(regexp = "^[a-z0-9-]+$",
                    message = "Use lower-case letters, numbers and hyphens") @Size(max = 80) String key,
            @NotBlank(message = "Label is required") @Size(max = 120) String label,
            @Size(max = 500) String helpText,
            @NotNull AttributeType dataType,
            @NotNull AttributeScope scope,
            @Size(max = 20) String unit,
            List<@Size(max = 120) String> options,
            Boolean filterable,
            Boolean comparable,
            Boolean required,
            Integer displayOrder
    ) {
    }
