package com.smashpoint.payment.beans;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public record MockPaymentRequest(
            @NotNull(message = "Choose the mock payment outcome") Boolean success,
            @Size(max = 300) String note
    ) {
    }
