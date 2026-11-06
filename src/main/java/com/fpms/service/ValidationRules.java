package com.fpms.service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Pure, side-effect free input validation rules shared by registration, profile and staff forms. */
public final class ValidationRules {

    public static final int NAME_MIN = 2;
    public static final int NAME_MAX = 100;
    public static final int EMAIL_MAX = 120;
    public static final int PASSWORD_MIN = 8;
    public static final int PASSWORD_MAX = 64;
    public static final int PHONE_DIGITS_MIN = 7;
    public static final int PHONE_DIGITS_MAX = 15;

    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern NAME = Pattern.compile("^[\\p{L}][\\p{L} .'-]*$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9]+$");

    private ValidationRules() {
    }

    public static String validateName(String name) {
        if (name == null || name.isBlank()) {
            return "Full name is required";
        }
        String trimmed = name.trim();
        if (trimmed.length() < NAME_MIN || trimmed.length() > NAME_MAX) {
            return "Full name must be between " + NAME_MIN + " and " + NAME_MAX + " characters";
        }
        if (!NAME.matcher(trimmed).matches()) {
            return "Full name may only contain letters, spaces, apostrophes, dots and hyphens";
        }
        return null;
    }

    public static String validateEmail(String email) {
        if (email == null || email.isBlank()) {
            return "Email is required";
        }
        String trimmed = email.trim();
        if (trimmed.length() > EMAIL_MAX) {
            return "Email must not exceed " + EMAIL_MAX + " characters";
        }
        if (!EMAIL.matcher(trimmed).matches()) {
            return "Email address format is invalid";
        }
        return null;
    }

    public static String validatePhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return "Phone number is required";
        }
        String normalized = normalizePhone(phone);
        if (!PHONE.matcher(normalized).matches()) {
            return "Phone number may only contain digits and an optional leading +";
        }
        int digits = normalized.startsWith("+") ? normalized.length() - 1 : normalized.length();
        if (digits < PHONE_DIGITS_MIN || digits > PHONE_DIGITS_MAX) {
            return "Phone number must contain between " + PHONE_DIGITS_MIN + " and " + PHONE_DIGITS_MAX + " digits";
        }
        return null;
    }

    public static String validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            return "Password is required";
        }
        if (password.length() < PASSWORD_MIN || password.length() > PASSWORD_MAX) {
            return "Password must be between " + PASSWORD_MIN + " and " + PASSWORD_MAX + " characters";
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (char c : password.toCharArray()) {
            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        if (!hasLetter || !hasDigit) {
            return "Password must contain at least one letter and one digit";
        }
        return null;
    }

    public static String normalizePhone(String phone) {
        return phone == null ? null : phone.trim().replaceAll("[\\s-]", "");
    }

    public static String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    /** Validates a registration form and returns field errors (empty map when valid). */
    public static Map<String, String> validateRegistration(String fullName, String email, String phone,
                                                           String password, String confirmPassword) {
        Map<String, String> errors = new LinkedHashMap<>();
        putIfError(errors, "fullName", validateName(fullName));
        putIfError(errors, "email", validateEmail(email));
        putIfError(errors, "phone", validatePhone(phone));
        putIfError(errors, "password", validatePassword(password));
        if (password != null && !password.equals(confirmPassword)) {
            errors.put("confirmPassword", "Password confirmation does not match");
        }
        return errors;
    }

    public static void putIfError(Map<String, String> errors, String field, String error) {
        if (error != null) {
            errors.put(field, error);
        }
    }
}
