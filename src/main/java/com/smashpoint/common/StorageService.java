package com.smashpoint.common;

import org.springframework.web.multipart.MultipartFile;

/**
 * Stores product media in the configured backend and resolves stored keys to CDN URLs.
 * Database rows keep only the object key (for example {@code products/2026/12/uuid.jpg}).
 */
public interface StorageService {

    /** Validates and uploads the file, returning the object key to persist. */
    String store(MultipartFile file);

    /** Resolves a stored key (or legacy path/external URL) to the public CDN URL. */
    String url(String storedPath);

    /**
     * Normalises admin input to a storage key. CDN URLs and provider object URLs are
     * stripped to their key; unrelated external URLs are preserved untouched.
     */
    String normalizeKey(String input);

    /** Best-effort removal of an object. External URLs are ignored. */
    void delete(String storedPath);
}
