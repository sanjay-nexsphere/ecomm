package com.smashpoint.complaint.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record MessageView(
            Long id, String authorType, String authorName, String message, boolean internal,
            Instant createdAt
    ) {
    }
