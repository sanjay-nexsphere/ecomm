package com.smashpoint.payment.beans;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public record RefundSummaryView(
            Long id, long amount, String status, String reason, String providerRefundId,
            Instant processedAt, Instant createdAt
    ) {
    }
