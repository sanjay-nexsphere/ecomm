package com.smashpoint.content.beans;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record PageRequest(
            @Size(max = 140) String slug,
            @NotBlank @Size(max = 180) String title,
            @NotBlank @Size(max = 20000) String content,
            @Size(max = 200) String seoTitle,
            @Size(max = 500) String seoDescription,
            Boolean published,
            Boolean showInFooter,
            Integer displayOrder,
            String effectiveDate
    ) {
    }
