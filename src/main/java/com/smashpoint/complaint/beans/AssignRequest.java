package com.smashpoint.complaint.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AssignRequest(
            @NotBlank(message = "Choose an assignee") @Size(max = 120) String assignedTo,
            @Size(max = 1000) String note
    ) {
    }
