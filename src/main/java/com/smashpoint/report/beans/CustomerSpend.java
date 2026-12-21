package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record CustomerSpend(
            Long userId, String name, String email, long orders, long spend
    ) {
    }
