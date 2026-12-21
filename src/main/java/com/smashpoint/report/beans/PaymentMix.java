package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record PaymentMix(String method, long count, long amount) {
    }
