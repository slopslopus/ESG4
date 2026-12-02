package ru.mirea.visitpass.android.util;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

public final class RequestValidator {

    private static final Pattern HH_MM = Pattern.compile("\\d{2}:\\d{2}");
    private static final LocalTime OPEN = LocalTime.of(8, 0);
    private static final LocalTime CLOSE = LocalTime.of(20, 0);

    private RequestValidator() {
    }

    public static Map<String, String> validate(String fullName,
            String docNumber, String hostId, String purpose, String visitDate,
            String timeFrom, String timeTo, Integer guestCount) {
        Map<String, String> errors = new LinkedHashMap<>();
        checkLength(errors, "visitorFullName", fullName, 2, 150,
                "2..150 chars required");
        if (isBlank(docNumber) || length(docNumber) > 30) {
            errors.put("visitorDocumentNumber", "1..30 chars required");
        }
        if (isBlank(hostId)) {
            errors.put("hostEmployeeId", "host required");
        }
        checkLength(errors, "purpose", purpose, 5, 1000,
                "5..1000 chars required");
        checkDate(errors, visitDate);
        checkTime(errors, timeFrom, timeTo);
        if (guestCount == null || guestCount < 1 || guestCount > 50) {
            errors.put("guestCount", "1..50 required");
        }
        return errors;
    }

    private static void checkLength(Map<String, String> errors, String key,
            String value, int min, int max, String message) {
        int n = length(value);
        if (n < min || n > max) {
            errors.put(key, message);
        }
    }

    private static void checkDate(Map<String, String> errors, String visitDate) {
        try {
            LocalDate date = LocalDate.parse(visitDate);
            if (date.isAfter(LocalDate.now().plusMonths(6))) {
                errors.put("visitDate", "max +6 months");
            }
        } catch (Exception e) {
            errors.put("visitDate", "yyyy-MM-dd required");
        }
    }

    private static void checkTime(Map<String, String> errors,
            String timeFrom, String timeTo) {
        final LocalTime from;
        final LocalTime to;
        try {
            from = LocalTime.parse(normTime(timeFrom));
            to = LocalTime.parse(normTime(timeTo));
        } catch (Exception e) {
            errors.put("timeFrom", "HH:mm required");
            return;
        }
        if (!from.isBefore(to)) {
            errors.put("timeFrom", "must be before timeTo");
            return;
        }
        if (from.isBefore(OPEN) || to.isAfter(CLOSE)) {
            errors.put("timeFrom", "window 08:00-20:00");
            return;
        }
        long mins = to.toSecondOfDay() / 60 - from.toSecondOfDay() / 60;
        if (mins < 15 || mins > 12 * 60) {
            errors.put("timeFrom", "duration 15m-12h");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static int length(String value) {
        return value == null ? 0 : value.trim().length();
    }

    private static String normTime(String raw) {
        if (raw != null && HH_MM.matcher(raw).matches()) {
            return raw + ":00";
        }
        return raw;
    }
}
