package com.smashpoint.auth.beans;

import io.jsonwebtoken.Claims;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record OtpResponse(
            String message,
            String maskedIdentifier,
            boolean newUser,
            String devCode,
            long expiresInSeconds,
            long resendAfterSeconds
    ) {
    }
