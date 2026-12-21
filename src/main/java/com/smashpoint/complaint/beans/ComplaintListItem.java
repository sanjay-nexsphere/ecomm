package com.smashpoint.complaint.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ComplaintListItem(
            Long id, String ticketNumber, String customerName, String contactEmail, String contactPhone,
            String orderNumber, String category, String subject, String status, String priority,
            String assignedTo, Instant slaDueAt, boolean overdue, Instant createdAt, Instant resolvedAt
    ) {
    }
