package com.smashpoint.content.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record PageSummary(
            Long id, String slug, String title, boolean showInFooter, int displayOrder, String effectiveDate
    ) {
    }
