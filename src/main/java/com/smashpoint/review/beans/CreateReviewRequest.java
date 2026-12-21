package com.smashpoint.review.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CreateReviewRequest(
            @NotNull(message = "Choose the item you want to review") Long orderItemId,
            @Min(value = 1, message = "Rating must be between 1 and 5")
            @Max(value = 5, message = "Rating must be between 1 and 5") int rating,
            @Size(max = 120) String title,
            @NotBlank(message = "Write a few words about the product")
            @Size(min = 10, max = 4000, message = "Review must be between 10 and 4000 characters")
            String comment,
            List<@Size(max = 1000) String> images
    ) {
    }
