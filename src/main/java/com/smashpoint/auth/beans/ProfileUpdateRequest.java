package com.smashpoint.auth.beans;

import io.jsonwebtoken.Claims;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record ProfileUpdateRequest(
            @jakarta.validation.constraints.NotBlank(message = "Name is required")
            @jakarta.validation.constraints.Size(max = 120) String name,
            @jakarta.validation.constraints.Email(message = "Enter a valid email") String email,
            @jakarta.validation.constraints.Pattern(regexp = "^$|^[6-9]\\d{9}$", message = "Enter a valid 10-digit mobile number")
            String phone
    ) {
    }
