package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record PriceHistoryView(
            Long id, long oldPrice, long newPrice, long oldMrp, long newMrp,
            String changedBy, String reason, Instant createdAt
    ) {
    }
