package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record SaleScheduleRequest(
            @NotNull @Min(1) Long salePrice,
            @NotNull Instant startsAt,
            @NotNull Instant endsAt
    ) {
    }
