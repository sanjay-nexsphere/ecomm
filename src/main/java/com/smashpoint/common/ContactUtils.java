package com.smashpoint.common;

import java.util.Locale;

public final class ContactUtils {

    private ContactUtils() {
    }

    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            throw ApiException.badRequest("Please enter an email address or mobile number.");
        }
        String value = raw.trim();
        if (value.contains("@")) {
            if (!value.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
                throw ApiException.badRequest("Please enter a valid email address.");
            }
            return value.toLowerCase(Locale.ROOT);
        }
        String digits = value.replaceAll("\\D", "");
        if (digits.length() == 12 && digits.startsWith("91")) {
            digits = digits.substring(2);
        }
        if (digits.length() == 11 && digits.startsWith("0")) {
            digits = digits.substring(1);
        }
        if (!digits.matches("^[6-9]\\d{9}$")) {
            throw ApiException.badRequest("Please enter a valid 10-digit Indian mobile number.");
        }
        return digits;
    }

    public static boolean isEmail(String value) {
        return value != null && value.contains("@");
    }

    public static String mask(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains("@")) {
            int at = value.indexOf('@');
            String local = value.substring(0, at);
            String visible = local.length() <= 2 ? local.substring(0, Math.min(2, local.length())) : local.substring(0, 2);
            return visible + "***" + value.substring(at);
        }
        if (value.length() >= 4) {
            return "******" + value.substring(value.length() - 4);
        }
        return "******";
    }
}
