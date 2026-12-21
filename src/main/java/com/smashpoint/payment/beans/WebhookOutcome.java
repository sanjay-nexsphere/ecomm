package com.smashpoint.payment.beans;

import java.time.Instant;
import java.util.Map;

public enum WebhookOutcome {
        PAID, FAILED, EXPIRED, CANCELLED, REFUND_PROCESSED, IGNORED
    }
