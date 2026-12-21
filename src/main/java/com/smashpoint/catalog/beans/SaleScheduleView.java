package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record SaleScheduleView(
            Long id, Long variantId, String sku, long salePrice,
            Instant startsAt, Instant endsAt, String status, Instant createdAt
    ) {
    }
