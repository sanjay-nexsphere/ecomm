package com.smashpoint.payment.beans;

import java.time.Instant;
import java.util.Map;

public record InitResult(String providerOrderId, String checkoutUrl, Instant expiresAt, String message) {
    }
