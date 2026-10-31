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
        ApiError fallback = new ApiError();
        fallback.message = "HTTP " + response.code();
        ResponseBody body = response.errorBody();
        if (body == null) {
            return fallback;
        }
        try {
            String text = body.string();
            if (text == null || text.isEmpty()) {
                return fallback;
            }
            ApiError parsed = GSON.fromJson(text, ApiError.class);
            if (parsed == null || parsed.message == null) {
                return fallback;
            }
            return parsed;
        } catch (IOException | RuntimeException e) {
            return fallback;
        }
    }
}
