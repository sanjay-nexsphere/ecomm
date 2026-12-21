package com.smashpoint.complaint.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ComplaintStats(
            long open, long overdue, long escalated, long resolvedThisMonth, long total,
            double averageResolutionHours, Map<String, Long> byStatus, Map<String, Long> byCategory
    ) {
    }
