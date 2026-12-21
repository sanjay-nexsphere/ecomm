package com.smashpoint.auth.beans;

import io.jsonwebtoken.Claims;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record AuthResponse(
            String token,
            String tokenType,
            Long expiresIn,
            UserSummary user,
            boolean guest,
            boolean twoFactorRequired,
            String challengeId,
            String maskedIdentifier,
            String devCode,
            String message
    ) {
    }
