package ru.mirea.visitpass.android.net;

import java.io.IOException;
import java.util.UUID;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import ru.mirea.visitpass.android.security.SessionManager;

public class AuthInterceptor implements Interceptor {

    private final SessionManager sessions;

    public AuthInterceptor(SessionManager sessions) {
        this.sessions = sessions;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request original = chain.request();
        String path = original.url().encodedPath();
        Request.Builder builder = original.newBuilder()
                .header("X-Correlation-ID", UUID.randomUUID().toString());
        if (!isAuthPath(path)) {
            String access = sessions.getAccess();
            if (access != null) {
                builder.header("Authorization", "Bearer " + access);
            }
        }
        return chain.proceed(builder.build());
    }

    private static boolean isAuthPath(String path) {
        return path.endsWith("auth/login") || path.endsWith("auth/refresh");
    }
}
