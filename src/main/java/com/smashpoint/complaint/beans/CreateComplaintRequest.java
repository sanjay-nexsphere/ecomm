package com.smashpoint.complaint.beans;

import com.smashpoint.complaint.entities.ComplaintCategory;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record CreateComplaintRequest(
            @Size(max = 120) String name,
            @Email(message = "Enter a valid email address") @Size(max = 160) String email,
            @Size(max = 30) String phone,
            @Size(max = 40) String orderNumber,
            @NotNull(message = "Choose a complaint category") ComplaintCategory category,
            @NotBlank(message = "Add a short subject") @Size(max = 200) String subject,
            @NotBlank(message = "Describe the issue") @Size(min = 20, max = 6000,
                    message = "Please describe the issue in 20 to 6000 characters") String description,
            List<@Size(max = 1000) String> images,
            @Size(max = 1000) String preferredResolution
    ) {
    }
