package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record LineCancelRequest(
            @Min(value = 1, message = "Quantity must be at least 1") int quantity,
            @NotBlank(message = "Add a cancellation reason") @Size(max = 300) String reason
    ) {
    }
