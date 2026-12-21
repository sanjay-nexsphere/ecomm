package com.smashpoint.payment.beans;

import java.time.Instant;
import java.util.Map;

public record LinkStatus(String status, String providerPaymentId, long amount) {
    }
