package com.smashpoint.common;

import java.util.Locale;
import java.util.Set;

/** The two media families supported for product galleries. */
public enum MediaKind {
    IMAGE, VIDEO;

    public static final String UNSUPPORTED_MESSAGE =
            "Only JPG, PNG, WEBP or GIF images and MP4, WEBM or MOV videos are allowed.";

    private static final Set<String> IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif");
    private static final Set<String> VIDEO_TYPES = Set.of(
            "video/mp4", "video/webm", "video/quicktime", "video/x-m4v", "video/ogg");
    private static final Set<String> IMAGE_EXTENSIONS = Set.of(
            ".jpg", ".jpeg", ".png", ".webp", ".gif");
    private static final Set<String> VIDEO_EXTENSIONS = Set.of(
            ".mp4", ".webm", ".mov", ".m4v", ".ogv", ".ogg");

    public static MediaKind fromContentType(String contentType) {
        if (contentType == null) {
            return null;
        }
        String normalized = contentType.toLowerCase(Locale.ROOT).trim();
        int semicolon = normalized.indexOf(';');
        if (semicolon >= 0) {
            normalized = normalized.substring(0, semicolon).trim();
        }
        if (IMAGE_TYPES.contains(normalized)) {
            return IMAGE;
        }
        if (VIDEO_TYPES.contains(normalized)) {
            return VIDEO;
        }
        return null;
    }

    /** Content type first, file extension as a fallback for clients that omit it. */
    public static MediaKind detect(String contentType, String filename) {
        MediaKind byType = fromContentType(contentType);
        if (byType != null) {
            return byType;
        }
        String extension = extension(filename);
        if (IMAGE_EXTENSIONS.contains(extension)) {
            return IMAGE;
        }
        if (VIDEO_EXTENSIONS.contains(extension)) {
            return VIDEO;
        }
        return null;
    }

    public String safeExtension(String filename) {
        String extension = extension(filename);
        if (extension.matches("\\.[a-z0-9]{1,8}")) {
            return extension;
        }
        return this == IMAGE ? ".jpg" : ".mp4";
    }

    public String contentTypeFor(String extension) {
        return switch (extension) {
            case ".png" -> "image/png";
            case ".webp" -> "image/webp";
            case ".gif" -> "image/gif";
            case ".webm" -> "video/webm";
            case ".mov" -> "video/quicktime";
            case ".m4v" -> "video/x-m4v";
            case ".ogv", ".ogg" -> "video/ogg";
            default -> this == IMAGE ? "image/jpeg" : "video/mp4";
        };
    }

    private static String extension(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot).toLowerCase(Locale.ROOT);
    }
}
