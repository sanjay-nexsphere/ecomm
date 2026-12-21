package com.smashpoint.auth.beans;

import com.smashpoint.auth.entities.OtpPurpose;
import io.jsonwebtoken.Claims;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record OtpVerifyRequest(
            @jakarta.validation.constraints.NotBlank(message = "Email or mobile is required") String identifier,
            @jakarta.validation.constraints.NotBlank(message = "Enter the 6-digit code")
            @jakarta.validation.constraints.Size(min = 6, max = 6, message = "Enter the 6-digit code") String code,
            OtpPurpose purpose,
            @jakarta.validation.constraints.Size(max = 120) String name
    ) {
    }
