package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record TrackRequest(
            @NotBlank(message = "Enter your order number") @Size(max = 40) String orderNumber,
            @NotBlank(message = "Enter the email or mobile used for the order")
            @Size(max = 160) String contact
    ) {
    }
