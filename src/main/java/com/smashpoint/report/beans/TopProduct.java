package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record TopProduct(
            Long productId, String name, String slug, String imageUrl, long units, long revenue
    ) {
    }
