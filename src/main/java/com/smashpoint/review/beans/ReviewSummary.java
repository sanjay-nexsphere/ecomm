package com.smashpoint.review.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ReviewSummary(
            BigDecimal averageRating, long totalReviews, long withImages,
            List<RatingBucket> distribution
    ) {
    }
