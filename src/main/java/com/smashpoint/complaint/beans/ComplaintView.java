package com.smashpoint.complaint.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ComplaintView(
            Long id, String ticketNumber, Long userId, String customerName, String contactEmail,
            String contactPhone, String orderNumber, String category, String subject,
            String description, List<String> images, String preferredResolution, String status,
            String priority, String assignedTo, Instant slaDueAt, Instant resolutionDueAt,
            boolean overdue, Instant acknowledgedAt, Instant firstResponseAt, Instant escalatedAt,
            int escalationLevel, Instant resolvedAt, Instant closedAt, String resolutionSummary,
            Integer satisfactionRating, String satisfactionFeedback, List<MessageView> messages,
            Instant createdAt, Instant updatedAt
    ) {
    }
