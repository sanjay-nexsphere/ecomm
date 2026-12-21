package com.smashpoint.payment.beans;

import java.time.Instant;
import java.util.Map;

public record WebhookEvent(
            String eventId,
            String providerOrderId,
            String providerPaymentId,
            String providerRefundId,
            WebhookOutcome outcome,
            long amount,
            String failureReason
    ) {
    }
