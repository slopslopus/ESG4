package ru.mirea.visitpass.android.net;

import com.google.gson.Gson;

import java.io.IOException;

import okhttp3.ResponseBody;
import retrofit2.Response;

public final class ErrorParser {

    private static final Gson GSON = new Gson();

    private ErrorParser() {
    }

    public static ApiError parse(Response<?> response) {
        ApiError fallback = fallback(response.code());
        String text = errorText(response);
        if (text == null || text.isEmpty()) {
            return fallback;
        }
        try {
            ApiError parsed = GSON.fromJson(text, ApiError.class);
            return parsed != null && parsed.message != null ? parsed : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static String errorText(Response<?> response) {
        try {
            return response.errorBody() == null ? null : response.errorBody().string();
        } catch (IOException e) {
            return null;
        }
    }

    private static ApiError fallback(int code) {
        ApiError error = new ApiError();
        error.message = "HTTP " + code;
        return error;
    }
}
