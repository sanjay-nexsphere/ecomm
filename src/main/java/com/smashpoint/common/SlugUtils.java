package com.smashpoint.common;

import java.text.Normalizer;
import java.util.Locale;

public final class SlugUtils {

    private SlugUtils() {
    }

    public static String slugify(String input) {
        if (input == null) {
            return "";
        }
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return normalized.length() > 180 ? normalized.substring(0, 180) : normalized;
    }

    public static String uniqueSlug(String base, java.util.function.Predicate<String> exists) {
        String slug = slugify(base);
        if (slug.isBlank()) {
            slug = "item";
        }
        String candidate = slug;
        int counter = 2;
        while (exists.test(candidate)) {
            candidate = slug + "-" + counter++;
        }
        return candidate;
    }
}
