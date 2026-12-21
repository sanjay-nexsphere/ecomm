package com.smashpoint.auth.beans;

import com.smashpoint.auth.entities.User;
import io.jsonwebtoken.Claims;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public record UserSummary(
            Long id,
            String name,
            String email,
            String phone,
            List<String> roles,
            boolean staff,
            boolean marketingConsent,
            boolean analyticsConsent,
            boolean emailVerified,
            boolean phoneVerified,
            boolean twoFactorEnabled,
            Instant createdAt
    ) {
        public static UserSummary from(User user) {
            return new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getPhone(),
                    user.getRoles().stream().map(Enum::name).sorted().toList(), user.isStaff(),
                    user.isMarketingConsent(), user.isAnalyticsConsent(), user.isEmailVerified(),
                    user.isPhoneVerified(), user.isTwoFactorEnabled(), user.getCreatedAt());
        }
    }
