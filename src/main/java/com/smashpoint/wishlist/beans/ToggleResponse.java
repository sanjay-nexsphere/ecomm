package com.smashpoint.wishlist.beans;

import java.time.Instant;
import java.util.List;

public record ToggleResponse(boolean wishlisted, long count, String message) {
    }
