package com.smashpoint.wishlist.beans;

import java.time.Instant;
import java.util.List;

public record WishlistSyncRequest(List<Long> productIds) {
    }
