package ru.mirea.visitpass.android.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;

import ru.mirea.visitpass.android.R;

/** Shared confirmation and temporary-password dialogs. */
public final class Dialogs {

    private Dialogs() {
    }

    public static void confirm(Context context, int message, Runnable onOk) {
        confirm(context, null, context.getString(message), android.R.string.ok, onOk);
    }

    public static void confirm(Context context, int title, int message, int ok, Runnable onOk) {
        confirm(context, context.getString(title), context.getString(message), ok, onOk);
    }

    public static void confirm(Context context, CharSequence title, CharSequence message,
            Runnable onOk) {
        confirm(context, title, message, android.R.string.ok, onOk);
    }

    public static void confirm(Context context, CharSequence title, CharSequence message,
            int ok, Runnable onOk) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        if (title != null) {
            builder.setTitle(title);
        }
        builder.setMessage(message)
                .setPositiveButton(ok, (d, w) -> {
                    if (onOk != null) {
                        onOk.run();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    public static void showTemporaryPassword(final Activity activity, final String password,
            final Runnable onCopied, final Runnable onDismissed) {
        activity.runOnUiThread(() -> {
            new AlertDialog.Builder(activity)
                    .setTitle(R.string.users_temp_title)
                    .setMessage(password == null ? "-" : password)
                    .setPositiveButton(R.string.users_copy,
                            (dialog, which) -> {
                                ClipboardManager clipboard =
                                        (ClipboardManager) activity.getSystemService(
                                                Context.CLIPBOARD_SERVICE);
                                clipboard.setPrimaryClip(
                                        ClipData.newPlainText("password", password));
                                if (onCopied != null) {
                                    onCopied.run();
                                }
                            })
                    .setNegativeButton(android.R.string.cancel,
                            (dialog, which) -> {
                                if (onDismissed != null) {
                                    onDismissed.run();
                                }
                            })
                    .show();
        });
    }
}
