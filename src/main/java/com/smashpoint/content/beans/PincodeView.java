package com.smashpoint.content.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record PincodeView(
            Long id, String pincode, String city, String state, Long warehouseId, String warehouseName,
            boolean codAvailable, int etaMinDays, int etaMaxDays, boolean active
    ) {
    }
