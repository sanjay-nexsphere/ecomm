package com.smashpoint.cart.beans;

import java.util.List;

public record AddItemRequest(
            @jakarta.validation.constraints.NotNull(message = "Choose a variant") Long variantId,
            @jakarta.validation.constraints.Min(value = 1, message = "Quantity must be at least 1")
            @jakarta.validation.constraints.Max(value = 10, message = "Maximum 10 units per line")
            Integer quantity
    ) {
    }
