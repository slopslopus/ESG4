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

    private CsvFiles() {
    }

    public static byte[] readBytes(ContentResolver resolver, Uri uri)
            throws IOException {
        InputStream in = resolver.openInputStream(uri);
        if (in == null) {
            throw new IOException("Cannot open " + uri);
        }
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[BUFFER];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } finally {
            in.close();
        }
    }

    public static String displayName(ContentResolver resolver, Uri uri) {
        Cursor cursor = resolver.query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME},
                null, null, null);
        if (cursor == null) {
            return "import.csv";
        }
        try {
            if (cursor.moveToFirst()) {
                String name = cursor.getString(0);
                return name == null || name.isEmpty() ? "import.csv" : name;
            }
            return "import.csv";
        } finally {
            cursor.close();
        }
    }

    public static void writeBytes(ContentResolver resolver, Uri uri,
            InputStream in) throws IOException {
        OutputStream out = resolver.openOutputStream(uri);
        if (out == null) {
            throw new IOException("Cannot open " + uri);
        }
        try {
            byte[] buf = new byte[BUFFER];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
            }
        } finally {
            try {
                in.close();
            } finally {
                out.close();
            }
        }
    }
}
