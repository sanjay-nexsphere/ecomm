package com.smashpoint.inventory.beans;

import java.time.Instant;

public record WarehouseView(
            Long id, String code, String name, String addressLine, String city, String state,
            String pincode, String phone, boolean active, int priority
    ) {
    }
