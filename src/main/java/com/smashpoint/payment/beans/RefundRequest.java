package com.smashpoint.payment.beans;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public record RefundRequest(
            @NotNull(message = "Enter the refund amount") @Min(value = 1, message = "Refund must be at least 1 paisa")
            Long amount,
            @NotBlank(message = "Enter a refund reason") @Size(max = 500) String reason
    ) {
    }
