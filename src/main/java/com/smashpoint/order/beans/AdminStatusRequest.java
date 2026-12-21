package com.smashpoint.order.beans;

import com.smashpoint.order.entities.OrderStatus;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AdminStatusRequest(
            @NotNull OrderStatus status,
            @Size(max = 500) String note,
            @Size(max = 120) String courierName,
            @Size(max = 80) String awb,
            @Size(max = 500) String trackingUrl,
            Instant etaAt
    ) {
    }
