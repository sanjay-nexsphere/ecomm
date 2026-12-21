package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AttributeDefinitionDto(
            Long id, String key, String label, String helpText, String dataType, String scope,
            String unit, List<String> options, boolean filterable, boolean comparable,
            boolean required, int displayOrder
    ) {
    }
