package com.smashpoint.returns.beans;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public record ReturnView(
            Long id, String returnNumber, String orderNumber, Long itemId, String productName,
            String sku, String imageUrl, int quantity, String resolution, String status, String reason,
            String description, List<String> images, long refundAmount, Long replacementVariantId,
            String replacementSku, String replacementOrderNumber, String adminNote,
            String rejectionReason, String customerName, String contactEmail, String contactPhone,
            Instant requestedAt, Instant approvedAt, Instant receivedAt, Instant completedAt
    ) {
    }
