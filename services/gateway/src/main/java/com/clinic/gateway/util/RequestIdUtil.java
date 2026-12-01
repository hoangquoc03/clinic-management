package com.clinic.gateway.util;

import java.util.UUID;
import java.util.regex.Pattern;

public final class RequestIdUtil {
    public static final String HEADER = "X-Request-ID";
    private static final Pattern VALID = Pattern.compile("[A-Za-z0-9._~-]{1,128}");

    private RequestIdUtil() {
    }

    public static boolean isValid(String value) {
        return value != null && VALID.matcher(value).matches();
    }

    public static String generate() {
        return UUID.randomUUID().toString();
    }
}
