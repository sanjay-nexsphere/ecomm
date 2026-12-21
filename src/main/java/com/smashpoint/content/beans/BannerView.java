package com.smashpoint.content.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record BannerView(
            Long id, String title, String subtitle, String ctaLabel, String targetUrl,
            String imageUrl, String theme, int position, boolean active, boolean publicOffer,
            Instant startsAt, Instant endsAt
    ) {
    }
