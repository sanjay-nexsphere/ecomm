package com.smashpoint.order.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AddressInput(
            @NotBlank(message = "Full name is required") @Size(max = 120) String fullName,
            @NotBlank(message = "Phone is required")
            @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit mobile number") String phone,
            @NotBlank(message = "Address line 1 is required") @Size(max = 200) String line1,
            @Size(max = 200) String line2,
            @NotBlank(message = "City is required") @Size(max = 80) String city,
            @NotBlank(message = "State is required") @Size(max = 80) String state,
            @NotBlank(message = "PIN code is required")
            @Pattern(regexp = "^[1-9][0-9]{5}$", message = "Enter a valid 6-digit PIN code") String pincode,
            @Size(max = 60) String country
    ) {
    }
