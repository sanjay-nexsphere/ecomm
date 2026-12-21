package com.smashpoint.payment.beans;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public record PaymentInitView(
            Long paymentId,
            String orderNumber,
            long amount,
            String currency,
            String provider,
            String method,
            String status,
            String checkoutUrl,
            String providerOrderId,
            Instant expiresAt,
            String message
    ) {
    }
