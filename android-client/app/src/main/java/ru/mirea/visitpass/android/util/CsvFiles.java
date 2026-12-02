package ru.mirea.visitpass.android.util;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

public final class CsvFiles {

    private static final int BUFFER = 8192;
    private static final String DEFAULT_NAME = "import.csv";

    private CsvFiles() {
    }

    public static byte[] readBytes(ContentResolver resolver, Uri uri)
            throws IOException {
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) {
                throw new IOException("Cannot open " + uri);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            copy(in, out);
            return out.toByteArray();
        }
    }

    public static String displayName(ContentResolver resolver, Uri uri) {
        try (Cursor cursor = resolver.query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME},
                null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                String name = cursor.getString(0);
                if (name != null && !name.isEmpty()) {
                    return name;
                }
            }
            return DEFAULT_NAME;
        }
    }

    public static void writeBytes(ContentResolver resolver, Uri uri,
            InputStream in) throws IOException {
        OutputStream out = resolver.openOutputStream(uri);
        if (out == null) {
            throw new IOException("Cannot open " + uri);
        }
        try (OutputStream closeOut = out; InputStream closeIn = in) {
            copy(closeIn, closeOut);
        }
    }

    private static void copy(InputStream in, OutputStream out)
            throws IOException {
        byte[] buf = new byte[BUFFER];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
    }
}
