package com.smashpoint.complaint.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ResolveRequest(
            @NotBlank(message = "Describe how the complaint was resolved")
            @Size(max = 3000) String resolution,
            @Size(max = 2000) String note
    ) {
    }
