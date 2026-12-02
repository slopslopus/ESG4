package ru.mirea.visitpass.android.util;

import java.util.Locale;
import java.util.regex.Pattern;

public final class UiFormat {

    private static final Pattern DATE_PREFIX =
            Pattern.compile("\\d{4}-\\d{2}-\\d{2}.*");

    private UiFormat() {
    }

    public static String statusRu(String status) {
        String key = upper(status);
        if (key == null) {
            return "-";
        }
        switch (key) {
            case "SUBMITTED":
                return "Подана";
            case "ISSUED":
                return "Выдана";
            case "COMPLETED":
                return "Завершена";
            case "CANCELLED":
                return "Отменена";
            default:
                return status;
        }
    }

    public static String riskRu(String risk) {
        String key = upper(risk);
        if (key == null) {
            return "-";
        }
        switch (key) {
            case "LOW":
                return "Низкий";
            case "MEDIUM":
                return "Средний";
            case "HIGH":
                return "Высокий";
            default:
                return risk;
        }
    }

    public static String boolRu(boolean value) {
        return value ? "Да" : "Нет";
    }

    public static String dateRu(String iso) {
        if (iso == null) {
            return "-";
        }
        if (!DATE_PREFIX.matcher(iso).matches()) {
            return iso;
        }
        return iso.substring(8, 10) + "." + iso.substring(5, 7) + "."
                + iso.substring(0, 4);
    }

    public static String avg1(double value) {
        return String.format(Locale.US, "%.1f", value);
    }

    private static String upper(String value) {
        return value == null ? null : value.toUpperCase(Locale.US);
    }
}
