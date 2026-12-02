package ru.mirea.visitpass.android.util;

import android.app.Activity;
import android.widget.Toast;

import ru.mirea.visitpass.android.net.ApiError;

public final class Ui {

    private Ui() {
    }

    public static void toast(final Activity activity, final String text) {
        activity.runOnUiThread(() -> {
            Toast.makeText(activity, text, Toast.LENGTH_SHORT).show();
        });
    }

    public static void showError(final Activity activity, final ApiError error) {
        toast(activity, error != null && error.message != null
                ? error.message : "HTTP error");
    }

    public static boolean dead(final Activity activity) {
        return activity == null || activity.isFinishing()
                || activity.isDestroyed();
    }
}
