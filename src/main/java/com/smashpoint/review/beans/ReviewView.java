package com.smashpoint.review.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ReviewView(
            Long id, Long productId, String productSlug, String productName, String productImageUrl,
            int rating, String title, String comment, List<String> images, String status,
            boolean verifiedPurchase, long helpfulCount, String reviewerName, String adminReply,
            Instant repliedAt, String rejectionReason, String orderNumber,
            Instant createdAt, Instant updatedAt
    ) {
    }
