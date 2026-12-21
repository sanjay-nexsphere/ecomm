package com.smashpoint.review.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record RejectReviewRequest(
            @NotBlank(message = "Tell us why the review is being rejected")
            @Size(max = 500) String reason
    ) {
    }
