package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record OrderListItem(
            String orderNumber, String status, String paymentStatus, long total, int itemCount,
            String itemSummary, String imageUrl, Instant placedAt, Instant deliveredAt,
            boolean canCancel, boolean canReturn, String shipmentStatus, String awb
    ) {
    }
