package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record FilterFacet(String key, String label, String scope, String dataType,
                              String unit, List<FilterOption> options) {
    }
