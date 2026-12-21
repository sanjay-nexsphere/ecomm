package com.smashpoint.cart.beans;

import java.util.List;

public record CartItemView(
            Long id, Long variantId, Long productId, String productSlug, String productName,
            String brand, String imageUrl, java.util.Map<String, String> options, long unitPrice,
            long mrp, int quantity, long lineTotal, int availableStock, boolean inStock,
            boolean active, int taxRate
    ) {
    }
