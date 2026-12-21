package com.smashpoint.content.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record BannerRequest(
            @NotBlank @Size(max = 160) String title,
            @Size(max = 400) String subtitle,
            @Size(max = 60) String ctaLabel,
            @Size(max = 500) String targetUrl,
            @Size(max = 1000) String imageUrl,
            @Size(max = 30) String theme,
            Integer position,
            Boolean active,
            Boolean publicOffer,
            Instant startsAt,
            Instant endsAt
    ) {
    }
