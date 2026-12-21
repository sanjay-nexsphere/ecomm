package com.smashpoint.auth.beans;

import jakarta.validation.constraints.NotEmpty;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record UserRow(
            Long id, String name, String email, String phone, List<String> roles, boolean enabled,
            boolean emailVerified, boolean phoneVerified, boolean twoFactorEnabled,
            boolean marketingConsent, Instant createdAt, Instant lastLoginAt,
            long orderCount, long totalSpent
    ) {
    }
