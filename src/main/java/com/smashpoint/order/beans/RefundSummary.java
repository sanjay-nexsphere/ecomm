package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record RefundSummary(
            Long id, long amount, String status, String reason, String providerRefundId,
            Instant processedAt, Instant createdAt
    ) {
    }
