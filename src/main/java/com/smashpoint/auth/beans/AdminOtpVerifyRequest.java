package com.smashpoint.auth.beans;

import io.jsonwebtoken.Claims;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record AdminOtpVerifyRequest(
            @jakarta.validation.constraints.NotBlank String challengeId,
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(min = 6, max = 6) String code
    ) {
    }
