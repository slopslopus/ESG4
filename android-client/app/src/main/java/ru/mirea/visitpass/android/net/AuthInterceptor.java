package ru.mirea.visitpass.android.net;

import java.io.IOException;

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
        if (isAuthPath(original.url().encodedPath())) {
            return chain.proceed(original);
        }
        String access = sessions.getAccess();
        if (access == null) {
            return chain.proceed(original);
        }
        return chain.proceed(original.newBuilder()
                .header("Authorization", "Bearer " + access)
                .build());
    }

    private static boolean isAuthPath(String path) {
        return path.endsWith("auth/login") || path.endsWith("auth/refresh");
    }
}
