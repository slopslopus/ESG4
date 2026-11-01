package ru.mirea.visitpass.android.util;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** Pure-Java client-side validation mirroring backend CreateRequestDto rules. */
public final class RequestValidator {

    private RequestValidator() {
    }

    public static Map<String, String> validate(String fullName,
            String docNumber, String hostId, String purpose, String visitDate,
            String timeFrom, String timeTo, Integer guestCount) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (fullName == null || fullName.trim().length() < 2
                || fullName.trim().length() > 150) {
            errors.put("visitorFullName", "2..150 chars required");
        }
        if (docNumber == null || docNumber.trim().isEmpty()
                || docNumber.trim().length() > 30) {
            errors.put("visitorDocumentNumber", "1..30 chars required");
        }
        if (hostId == null || hostId.trim().isEmpty()) {
            errors.put("hostEmployeeId", "host required");
        }
        if (purpose == null || purpose.trim().length() < 5
                || purpose.trim().length() > 1000) {
            errors.put("purpose", "5..1000 chars required");
        }
        LocalDate date = null;
        try {
            date = LocalDate.parse(visitDate);
            if (date.isAfter(LocalDate.now().plusMonths(6))) {
                errors.put("visitDate", "max +6 months");
            }
        } catch (Exception e) {
            errors.put("visitDate", "yyyy-MM-dd required");
        }
        try {
            LocalTime from = LocalTime.parse(normTime(timeFrom));
            LocalTime to = LocalTime.parse(normTime(timeTo));
            LocalTime open = LocalTime.of(8, 0);
            LocalTime close = LocalTime.of(20, 0);
            if (!from.isBefore(to)) {
                errors.put("timeFrom", "must be before timeTo");
            } else if (from.isBefore(open) || to.isAfter(close)) {
                errors.put("timeFrom", "window 08:00-20:00");
            } else {
                long mins = to.toSecondOfDay() / 60 - from.toSecondOfDay() / 60;
                if (mins < 15 || mins > 12 * 60) {
                    errors.put("timeFrom", "duration 15m-12h");
                }
            }
        } catch (Exception e) {
            errors.put("timeFrom", "HH:mm required");
        }
        if (guestCount == null || guestCount < 1 || guestCount > 50) {
            errors.put("guestCount", "1..50 required");
        }
        return errors;
    }

    private static String normTime(String raw) {
        if (raw != null && raw.matches("\\d{2}:\\d{2}")) {
            return raw + ":00";
        }
        return raw;
    }
}
