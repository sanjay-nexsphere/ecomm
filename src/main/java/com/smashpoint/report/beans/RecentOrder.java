package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record RecentOrder(
            String orderNumber, String customerName, long total, String status, String paymentStatus,
            Instant createdAt
    ) {
    }
