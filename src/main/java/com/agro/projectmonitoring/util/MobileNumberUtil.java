package com.agro.projectmonitoring.util;

public final class MobileNumberUtil {

    private static final String INDIAN_MOBILE_REGEX = "^[6-9][0-9]{9}$";

    private MobileNumberUtil() {
    }

    public static String normalize(String mobileNumber) {
        if (mobileNumber == null) {
            throw new IllegalArgumentException(
                    "Mobile number cannot be null"
            );
        }

        String normalized = mobileNumber.trim()
                .replace(" ", "")
                .replace("-", "");

        if (normalized.startsWith("+91")) {
            normalized = normalized.substring(3);
        } else if (normalized.startsWith("91")
                && normalized.length() == 12) {
            normalized = normalized.substring(2);
        }

        if (!normalized.matches(INDIAN_MOBILE_REGEX)) {
            throw new IllegalArgumentException(
                    "Invalid Indian mobile number"
            );
        }

        return normalized;
    }
}