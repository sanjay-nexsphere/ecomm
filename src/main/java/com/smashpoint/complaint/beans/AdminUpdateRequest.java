package com.smashpoint.complaint.beans;

import com.smashpoint.complaint.entities.ComplaintPriority;
import com.smashpoint.complaint.entities.ComplaintStatus;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AdminUpdateRequest(
            ComplaintStatus status,
            ComplaintPriority priority,
            @Size(max = 120) String assignedTo,
            @Size(max = 2000) String note
    ) {
    }
