package com.smashpoint.auth.beans;

import com.smashpoint.auth.entities.OtpPurpose;
import io.jsonwebtoken.Claims;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record OtpRequest(
            @jakarta.validation.constraints.NotBlank(message = "Email or mobile is required") String identifier,
            OtpPurpose purpose
    ) {
    }
