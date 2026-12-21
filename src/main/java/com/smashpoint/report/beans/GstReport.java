package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record GstReport(
            Instant from, Instant to, String gstin, String legalName, String placeOfSupply,
            long taxableValue, long cgst, long sgst, long igst, long totalTax, long invoiceCount,
            long refundedValue, List<GstRow> rows
    ) {
    }
