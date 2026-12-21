package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record ReturnReport(
            Instant from, Instant to, long requested, long approved, long received, long completed,
            long rejected, long cancelled, long refunded, long exchanges, long refundAmount,
            List<StatusCount> statuses, List<TopProduct> topReturned
    ) {
    }
