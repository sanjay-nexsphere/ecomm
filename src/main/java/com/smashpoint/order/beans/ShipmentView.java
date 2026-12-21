package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ShipmentView(
            String courierName, String awb, String trackingUrl, String labelUrl, String status,
            Instant shippedAt, Instant deliveredAt, Instant etaAt
    ) {
    }
