package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record SalesReport(
            Instant from, Instant to, long gross, long discounts, long shipping, long codFees,
            long tax, long refunds, long net, long orders, long units, long averageOrderValue,
            List<DailyPoint> series, List<StatusCount> statuses, List<PaymentMix> payments,
            List<CategorySales> categories, List<TopProduct> topProducts, List<CouponUsage> coupons
    ) {
    }
