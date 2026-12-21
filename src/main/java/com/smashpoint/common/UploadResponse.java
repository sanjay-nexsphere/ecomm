package com.smashpoint.common;

/**
 * Upload result. {@code key} is the value to persist on the product; {@code url} is the
 * CDN-resolved URL an editor can preview immediately.
 */
public record UploadResponse(String key, String url, String type) {
}
