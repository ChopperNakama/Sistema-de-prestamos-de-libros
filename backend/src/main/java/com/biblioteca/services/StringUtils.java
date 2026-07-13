package com.biblioteca.services;

public final class StringUtils {

    private StringUtils() {
    }

    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public static String clean(String value) {
        return value == null ? null : value.trim();
    }

    public static String trimToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    public static String blankToNull(String value) {
        return trimToNull(value);
    }

    public static String nullSafe(String value) {
        return value == null ? "" : value;
    }

    public static String maskEmail(String email) {
        int atIndex = email.indexOf("@");
        if (atIndex <= 0) {
            return email;
        }
        String localPart = email.substring(0, atIndex);
        int visibleCharacters = Math.min(4, localPart.length());
        String visiblePart = localPart.substring(0, visibleCharacters);
        return visiblePart + "****" + email.substring(atIndex);
    }

}
