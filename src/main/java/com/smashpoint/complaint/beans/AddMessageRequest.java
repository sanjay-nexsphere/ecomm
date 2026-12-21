package com.smashpoint.complaint.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AddMessageRequest(
            @NotBlank(message = "Write a message") @Size(max = 4000) String message
    ) {
    }
