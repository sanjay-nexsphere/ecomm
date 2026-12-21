package com.smashpoint.payment.beans;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public record PaymentStatusView(
            String orderNumber,
            String orderStatus,
            String paymentStatus,
            String method,
            long orderTotal,
            long amountPaid,
            long amountRefunded,
            boolean paymentRequired,
            boolean paid,
            boolean expired,
            Instant reservationExpiresAt,
            List<PaymentAttemptView> attempts,
            PaymentInitView activePayment
    ) {
    }
