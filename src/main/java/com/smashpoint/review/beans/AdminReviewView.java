package com.smashpoint.review.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AdminReviewView(
            Long id, Long productId, String productSlug, String productName, int rating, String title,
            String comment, List<String> images, String status, boolean verifiedPurchase,
            long helpfulCount, String customerName, String customerEmail, String orderNumber,
            String adminReply, Instant repliedAt, String moderatedBy, Instant moderatedAt,
            String rejectionReason, Instant createdAt, Instant updatedAt
    ) {
    }
