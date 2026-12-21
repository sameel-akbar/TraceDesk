package com.tracedesk.util;

import java.time.LocalDate;
import java.util.regex.Pattern;

public final class Validator {
    private static final Pattern EMAIL = Pattern.compile(
            "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$");
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._-]{3,30}$");

    private Validator() {
    }

    public static String required(String value, String fieldName) throws ValidationException {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            throw new ValidationException(fieldName + " is required.");
        }
        return trimmed;
    }

    public static String maxLength(String value, int max, String fieldName) throws ValidationException {
        String safe = value == null ? "" : value.trim();
        if (safe.length() > max) {
            throw new ValidationException(fieldName + " cannot exceed " + max + " characters.");
        }
        return safe;
    }

    public static String singleLine(String value, int max, String fieldName, boolean required)
            throws ValidationException {
        String safe = required ? required(value, fieldName) : (value == null ? "" : value.trim());
        safe = maxLength(safe, max, fieldName);
        for (int i = 0; i < safe.length(); i++) {
            char c = safe.charAt(i);
            if (Character.isISOControl(c)) {
                throw new ValidationException(fieldName + " must not contain line breaks or control characters.");
            }
        }
        return safe;
    }

    public static String username(String value) throws ValidationException {
        String username = required(value, "Username");
        if (!USERNAME.matcher(username).matches()) {
            throw new ValidationException(
                    "Username must be 3-30 characters and may contain letters, numbers, dot, dash, and underscore.");
        }
        return username;
    }

    public static String optionalEmail(String value) throws ValidationException {
        String email = value == null ? "" : value.trim();
        if (email.length() > 254) {
            throw new ValidationException("Email address cannot exceed 254 characters.");
        }
        if (!email.isEmpty() && !EMAIL.matcher(email).matches()) {
            throw new ValidationException("Enter a valid email address.");
        }
        return email;
    }

    public static void strongPassword(char[] password) throws ValidationException {
        if (password == null || password.length < 8) {
            throw new ValidationException("Password must contain at least 8 characters.");
        }
        if (password.length > 128) {
            throw new ValidationException("Password cannot exceed 128 characters.");
        }
        boolean upper = false;
        boolean lower = false;
        boolean digit = false;
        boolean special = false;
        for (char c : password) {
            upper |= Character.isUpperCase(c);
            lower |= Character.isLowerCase(c);
            digit |= Character.isDigit(c);
            special |= !Character.isLetterOrDigit(c);
        }
        if (!(upper && lower && digit && special)) {
            throw new ValidationException(
                    "Password must include uppercase, lowercase, number, and special character.");
        }
    }

    public static void eventDate(LocalDate date) throws ValidationException {
        if (date == null) {
            throw new ValidationException("Item date is required.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new ValidationException("Item date cannot be in the future.");
        }
    }

    public static void claimDate(LocalDate date) throws ValidationException {
        if (date == null) {
            throw new ValidationException("Claim date is required.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new ValidationException("Claim date cannot be in the future.");
        }
    }

    public static boolean looksLikeEmail(String value) {
        return value != null && EMAIL.matcher(value.trim()).matches();
    }
}
