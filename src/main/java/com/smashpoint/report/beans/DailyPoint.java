package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record DailyPoint(String date, long revenue, long orders, long units) {
    }
