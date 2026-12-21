package com.smashpoint.auth.beans;

import io.jsonwebtoken.Claims;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record LoginRequest(
            @jakarta.validation.constraints.NotBlank(message = "Email or mobile is required") String identifier,
            @jakarta.validation.constraints.NotBlank(message = "Password is required") String password
    ) {
    }
