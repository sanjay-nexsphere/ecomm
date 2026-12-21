package com.smashpoint.payment.beans;

import com.smashpoint.payment.entities.PaymentMethod;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public record RetryPaymentRequest(
            @NotNull(message = "Choose a payment method") PaymentMethod method,
            @Size(max = 160) String contact
    ) {
    }
