package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record Kpi(
            long revenue, long netRevenue, long orders, long averageOrderValue, long units,
            long refunds, long newCustomers, long delivered, long cancelled, long pendingPayments
    ) {
    }
