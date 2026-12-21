package com.smashpoint.review.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ReplyRequest(
            @NotBlank(message = "Write a reply") @Size(max = 2000) String message
    ) {
    }
