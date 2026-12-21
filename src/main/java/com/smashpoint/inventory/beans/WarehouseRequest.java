package com.smashpoint.inventory.beans;

import java.time.Instant;

public record WarehouseRequest(
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 30) String code,
            @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max = 120) String name,
            @jakarta.validation.constraints.Size(max = 250) String addressLine,
            @jakarta.validation.constraints.Size(max = 80) String city,
            @jakarta.validation.constraints.Size(max = 80) String state,
            @jakarta.validation.constraints.Pattern(regexp = "^$|^[1-9][0-9]{5}$") String pincode,
            @jakarta.validation.constraints.Size(max = 20) String phone,
            Boolean active,
            Integer priority
    ) {
    }
