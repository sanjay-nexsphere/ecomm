package com.smashpoint.auth.beans;

import io.jsonwebtoken.Claims;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record AddressRequest(
            @jakarta.validation.constraints.Size(max = 40) String label,
            @jakarta.validation.constraints.NotBlank(message = "Full name is required") String fullName,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit mobile number")
            String phone,
            @jakarta.validation.constraints.NotBlank(message = "Address line 1 is required") String line1,
            String line2,
            @jakarta.validation.constraints.NotBlank(message = "City is required") String city,
            @jakarta.validation.constraints.NotBlank(message = "State is required") String state,
            @jakarta.validation.constraints.NotBlank
            @jakarta.validation.constraints.Pattern(regexp = "^[1-9][0-9]{5}$", message = "Enter a valid 6-digit PIN code")
            String pincode,
            Boolean defaultShipping,
            Boolean defaultBilling
    ) {
    }
