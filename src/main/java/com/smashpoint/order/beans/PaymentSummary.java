package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record PaymentSummary(
            Long id, String provider, String method, String status, long amount,
            String providerPaymentId, Instant paidAt, Instant createdAt
    ) {
    }
