package com.smashpoint.payment.beans;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public record PaymentAttemptView(
            Long id,
            String provider,
            String method,
            String status,
            long amount,
            String providerOrderId,
            String providerPaymentId,
            String failureReason,
            int attemptNumber,
            Instant createdAt,
            Instant paidAt
    ) {
    }
