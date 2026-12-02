package ru.mirea.visitpass.android.ui;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

public final class Forms {

    private Forms() {
    }

    public static ArrayAdapter<String> setup(Context context, Spinner spinner, String[] items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(context,
                android.R.layout.simple_spinner_item, items);
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        return adapter;
    }

    public static int indexOf(String[] values, String current, int def) {
        if (values == null) {
            return def;
        }
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(current)) {
                return i;
            }
        }
        return Math.min(def, values.length - 1);
    }

    public static int indexOfIgnoreCase(String[] values, String current, int def) {
        if (current == null) {
            return indexOf(values, null, def);
        }
        if (values == null) {
            return def;
        }
        for (int i = 0; i < values.length; i++) {
            if (values[i].equalsIgnoreCase(current)) {
                return i;
            }
        }
        return Math.min(def, values.length - 1);
    }

    public static Integer parseIntOrNull(EditText field) {
        if (field == null) {
            return null;
        }
        return parseIntOrNull(field.getText().toString());
    }

    public static Integer parseIntOrNull(String raw) {
        if (raw == null) {
            return null;
        }
        String text = raw.trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(text);
        } catch (Exception e) {
            return null;
        }
    }

    public static void setLoading(final Activity activity, final View progress,
            final View form, final boolean loading) {
        activity.runOnUiThread(() -> {
            progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            form.setVisibility(loading ? View.GONE : View.VISIBLE);
        });
    }

    public static void setError(final Activity activity, final TextView errorText,
            final String text) {
        activity.runOnUiThread(() -> {
            errorText.setText(text == null ? "" : text);
            errorText.setVisibility(
                    text == null || text.isEmpty() ? View.GONE : View.VISIBLE);
        });
    }
}
