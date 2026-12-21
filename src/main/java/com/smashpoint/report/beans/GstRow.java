package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record GstRow(
            int rate, long taxableValue, long cgst, long sgst, long igst, long totalTax, long invoices
    ) {
    }
