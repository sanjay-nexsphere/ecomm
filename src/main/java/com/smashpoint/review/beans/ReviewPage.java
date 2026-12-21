package com.smashpoint.review.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ReviewPage(
            ReviewSummary summary, List<ReviewView> items, int page, int size,
            long totalElements, int totalPages
    ) {
    }
