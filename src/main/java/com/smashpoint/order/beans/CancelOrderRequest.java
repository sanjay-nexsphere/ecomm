package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record CancelOrderRequest(
            @NotBlank(message = "Tell us why you are cancelling") @Size(max = 300) String reason
    ) {
    }
