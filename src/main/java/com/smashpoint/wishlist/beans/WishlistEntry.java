package com.smashpoint.wishlist.beans;

import com.smashpoint.catalog.beans.ProductSummary;
import java.time.Instant;
import java.util.List;

public record WishlistEntry(Long id, ProductSummary product, Instant addedAt) {
    }
