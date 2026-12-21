package com.smashpoint.catalog.beans;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record CategorySummary(
            Long id, String slug, String name, String tagline, String description,
            String imageUrl, String accentColor, long productCount, int taxRate, String hsnCode,
            int returnWindowDays, int warrantyMonths, int displayOrder, boolean active,
            String metaTitle, String metaDescription
    ) {
    }
