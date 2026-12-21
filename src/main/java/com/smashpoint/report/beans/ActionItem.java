package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record ActionItem(String type, String label, long count, String path) {
    }
