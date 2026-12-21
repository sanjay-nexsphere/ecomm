package com.smashpoint.payment.beans;

import java.time.Instant;
import java.util.Map;

public record RefundResult(String providerRefundId, boolean completed, String failureReason) {
    }
