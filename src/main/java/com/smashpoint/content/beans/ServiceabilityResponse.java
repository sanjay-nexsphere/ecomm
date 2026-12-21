package com.smashpoint.content.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record ServiceabilityResponse(
            boolean serviceable, String pincode, String city, String state, boolean codAvailable,
            int etaMinDays, int etaMaxDays, String warehouse, String message
    ) {
    }
