package com.smashpoint.report.beans;

import java.time.Instant;
import java.util.List;

public record InventoryReport(
            long stockRows, long skus, long units, long reservedUnits, long lowStock, long outOfStock,
            long retailValue, List<InventoryRow> rows
    ) {
    }
