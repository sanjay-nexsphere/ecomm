package com.smashpoint.notification.service;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Small helper for building template variable maps that may legitimately contain null
 * values (for example an optional guest order number or admin note).
 */
public final class NotificationVariables {

    private NotificationVariables() {
    }

    public static Map<String, Object> of(Object... keyValues) {
        if (keyValues == null || keyValues.length % 2 != 0) {
            throw new IllegalArgumentException("Notification variables must be key/value pairs.");
        }
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            if (!(keyValues[i] instanceof String key) || key.isBlank()) {
                throw new IllegalArgumentException("Notification variable names must be non-blank strings.");
            }
            map.put(key, keyValues[i + 1]);
        }
        return map;
    }
}
