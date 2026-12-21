package com.smashpoint.content.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record PincodeRequest(
            @NotBlank @Pattern(regexp = "^[1-9][0-9]{5}$", message = "Enter a valid 6-digit PIN code") String pincode,
            @NotBlank @Size(max = 80) String city,
            @NotBlank @Size(max = 80) String state,
            @NotNull Long warehouseId,
            Boolean codAvailable,
            @Min(0) @Max(30) Integer etaMinDays,
            @Min(0) @Max(60) Integer etaMaxDays,
            Boolean active
    ) {
    }
