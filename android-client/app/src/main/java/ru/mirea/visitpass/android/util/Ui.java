package ru.mirea.visitpass.android.util;

import android.app.Activity;

import ru.mirea.visitpass.android.net.ApiError;

public final class Ui {

    private Ui() {
    }

    public static void toast(final Activity activity, final String text) {
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                android.widget.Toast.makeText(activity, text,
                        android.widget.Toast.LENGTH_SHORT).show();
            }
        });
    }

    public static void showError(final Activity activity, final ApiError error) {
        final String text = error != null && error.message != null
                ? error.message : "HTTP error";
        toast(activity, text);
    }

    public static boolean dead(final Activity activity) {
        return activity == null || activity.isFinishing()
                || activity.isDestroyed();
    }
}
