package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record CouponUsage(String code, long orders, long discount, long revenue) {
    }
