package com.smashpoint.content.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record PageView(
            Long id, String slug, String title, String content, String seoTitle, String seoDescription,
            boolean published, boolean showInFooter, int displayOrder, String effectiveDate,
            Instant updatedAt
    ) {
    }
