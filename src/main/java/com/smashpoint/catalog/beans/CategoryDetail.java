package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record CategoryDetail(
            CategorySummary category,
            List<AttributeDefinitionDto> attributes,
            String sizeChart,
            String returnPolicy
    ) {
    }
