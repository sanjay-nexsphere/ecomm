package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record Dashboard(
            Instant from, Instant to, Kpi kpis, List<DailyPoint> series, List<StatusCount> statuses,
            List<PaymentMix> payments, List<TopProduct> topProducts, List<LowStock> lowStock,
            List<ActionItem> actions, List<RecentOrder> recentOrders
    ) {
    }
