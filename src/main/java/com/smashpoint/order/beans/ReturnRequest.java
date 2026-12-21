package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ReturnRequest(
            @NotNull(message = "Choose an order item") Long orderItemId,
            @Min(value = 1, message = "Quantity must be at least 1") int quantity,
            @NotNull ReturnResolution resolution,
            @NotBlank(message = "Choose a reason") @Size(max = 120) String reason,
            @Size(max = 2000) String description,
            List<@Size(max = 1000) String> images,
            Long replacementVariantId
    ) {
    }
