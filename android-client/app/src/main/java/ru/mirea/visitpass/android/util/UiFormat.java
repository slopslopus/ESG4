package ru.mirea.visitpass.android.util;

import java.util.Locale;

/** Pure-Java Russian labels for status/risk/date/numbers. */
public final class UiFormat {

    private UiFormat() {
    }

    public static String statusRu(String status) {
        if (status == null) {
            return "-";
        }
        switch (status.toUpperCase(Locale.US)) {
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
        if (risk == null) {
            return "-";
        }
        switch (risk.toUpperCase(Locale.US)) {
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
        if (iso == null || !iso.matches("\\d{4}-\\d{2}-\\d{2}.*")) {
            return iso == null ? "-" : iso;
        }
        return iso.substring(8, 10) + "." + iso.substring(5, 7) + "."
                + iso.substring(0, 4);
    }

    public static String avg1(double value) {
        return String.format(Locale.US, "%.1f", value);
    }
}
