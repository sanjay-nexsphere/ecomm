package com.smashpoint.cart.beans;

import java.util.List;

public record UpdateQuantityRequest(
            @jakarta.validation.constraints.Min(value = 0, message = "Quantity cannot be negative")
            @jakarta.validation.constraints.Max(value = 10, message = "Maximum 10 units per line")
            Integer quantity
    ) {
    }
