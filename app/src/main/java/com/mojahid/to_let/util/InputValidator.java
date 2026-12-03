package com.mojahid.to_let.util;

import java.util.regex.Pattern;

public final class InputValidator {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$",
            Pattern.CASE_INSENSITIVE
    );

    // E.164 phone number with country code, e.g. +15551234567 or +8801712345678
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+[1-9]\\d{6,14}$");
    private static final Pattern OTP_PATTERN = Pattern.compile("^\\d{6}$");

    private InputValidator() {
    }

    public static String normalizePhone(String value) {
        if (value == null) return "";
        return value.trim().replaceAll("[\\s()-]", "");
    }

    public static String maskPhone(String value) {
        String normalized = normalizePhone(value);
        if (normalized.length() <= 6) {
            return normalized;
        }
        String prefix = normalized.substring(0, Math.min(5, normalized.length() - 3));
        String suffix = normalized.substring(normalized.length() - 3);
        return prefix + " XXX XXX" + suffix;
    }

    public static String validateName(String value, String fieldName) {
        String trimmed = value != null ? value.trim() : "";
        if (trimmed.isEmpty()) {
            return fieldName + " is required";
        }
        if (trimmed.length() > 50) {
            return fieldName + " must be 50 characters or fewer";
        }
        return null;
    }

    public static String validateEmail(String value) {
        String trimmed = value != null ? value.trim() : "";
        if (trimmed.isEmpty()) {
            return "Email address is required";
        }
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            return "Enter a valid email address";
        }
        return null;
    }

    public static String validatePhone(String value) {
        String normalized = normalizePhone(value);
        if (normalized.isEmpty()) {
            return "Mobile number is required";
        }
        if (!PHONE_PATTERN.matcher(normalized).matches()) {
            return "Include country code, e.g. +880 1712 345678";
        }
        return null;
    }

    public static String validatePassword(String value, int maxLength) {
        String raw = value != null ? value : "";
        if (raw.isEmpty()) {
            return "Password is required";
        }
        if (raw.length() < 6) {
            return "Password must be at least 6 characters";
        }
        if (maxLength > 0 && raw.length() > maxLength) {
            return "Password must be " + maxLength + " characters or fewer";
        }
        return null;
    }

    public static String validateConfirmPassword(String password, String confirmPassword) {
        if (confirmPassword == null || confirmPassword.isEmpty()) {
            return "Please re-enter your password";
        }
        if (!confirmPassword.equals(password)) {
            return "Passwords do not match";
        }
        return null;
    }

    public static String validateOtp(String otp) {
        String trimmed = otp != null ? otp.trim() : "";
        if (!OTP_PATTERN.matcher(trimmed).matches()) {
            return "Enter the 6-digit verification code";
        }
        return null;
    }

    public static String validateLengthRange(String value, String fieldName, int min, int max) {
        String trimmed = value != null ? value.trim() : "";
        if (trimmed.length() < min) {
            return min == 1
                    ? fieldName + " is required"
                    : fieldName + " must be at least " + min + " characters";
        }
        if (max > 0 && trimmed.length() > max) {
            return fieldName + " must be " + max + " characters or fewer";
        }
        return null;
    }

    public static String validateCoordinates(Double lat, Double lng) {
        if (lat == null || lng == null || Double.isNaN(lat) || Double.isNaN(lng)) {
            return "Pin the building location on the map";
        }
        if (lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) {
            return "Invalid map coordinates";
        }
        return null;
    }

    public static String validateTotalFloors(int totalFloors) {
        if (totalFloors < 1 || totalFloors > 50) {
            return "Total floors must be between 1 and 50";
        }
        return null;
    }

    public static String validateFloorNumber(int floorNumber, int totalFloors) {
        if (floorNumber < 1 || floorNumber > totalFloors) {
            return "Floor must be between 1 and " + totalFloors;
        }
        return null;
    }

    public static String validateBedrooms(int bedrooms) {
        if (bedrooms < 0 || bedrooms > 10) {
            return "Bedrooms must be between 0 (studio) and 10";
        }
        return null;
    }

    public static String validateBathrooms(int bathrooms) {
        if (bathrooms < 1 || bathrooms > 10) {
            return "Bathrooms must be between 1 and 10";
        }
        return null;
    }

    public static String validateRentAmount(double rent) {
        if (Double.isNaN(rent) || rent < 1.0) {
            return "Monthly rent must be at least 1";
        }
        return null;
    }

    public static String validateSizeSqFt(Integer sizeSqFt) {
        if (sizeSqFt == null) {
            return null;
        }
        if (sizeSqFt < 1 || sizeSqFt > 100000) {
            return "Size must be between 1 and 100,000 sq ft";
        }
        return null;
    }

    public static String validateNote(String note) {
        if (note != null && note.length() > 500) {
            return "Note must be 500 characters or fewer";
        }
        return null;
    }

    public static String validateChatMessage(String message) {
        String trimmed = message != null ? message.trim() : "";
        if (trimmed.isEmpty()) {
            return "Enter a message";
        }
        if (trimmed.length() > 2000) {
            return "Message must be 2000 characters or fewer";
        }
        return null;
    }

    private static final Pattern BD_MOBILE_PATTERN = Pattern.compile("^(?:\\+?880|0)1[3-9]\\d{8}$");

    /** Website rule for local forms: Bangladeshi mobile with or without +880, spaces or dashes ignored. */
    public static boolean isBdMobile(String value) {
        return value != null && BD_MOBILE_PATTERN.matcher(value.replaceAll("[\\s-]", "")).matches();
    }

    public static boolean isEmail(String value) {
        return value != null && EMAIL_PATTERN.matcher(value.trim()).matches();
    }
}
