package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record CustomerReport(
            Instant from, Instant to, long newCustomers, long activeCustomers, long repeatCustomers,
            long orders, long revenue, List<CustomerSpend> topCustomers
    ) {
    }
