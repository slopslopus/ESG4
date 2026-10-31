package ru.mirea.visitpass.android.net;

import android.content.Context;
import android.util.Log;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import ru.mirea.visitpass.android.BuildConfig;
import ru.mirea.visitpass.android.security.SessionManager;
import ru.mirea.visitpass.android.security.TokenStorage;

public final class ApiClient {

    private static final String TAG = "ApiClient";
    private static final long TIMEOUT_SECONDS = 15;

    private static volatile ApiClient instance;

    private final VisitPassApi api;

    private ApiClient(Context context) {
        SessionManager sessions = SessionManager.get();
        TokenStorage storage = new TokenStorage(context);

        OkHttpClient plainHttp = new OkHttpClient.Builder()
                .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .addInterceptor(new CorrelationIdInterceptor())
                .addInterceptor(new RequestLogInterceptor())
                .build();
        VisitPassApi plainApi = new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(plainHttp)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(VisitPassApi.class);

        OkHttpClient authedHttp = plainHttp.newBuilder()
                .addInterceptor(new AuthInterceptor(sessions))
                .authenticator(new RefreshAuthenticator(sessions, storage, plainApi))
                .build();
        api = new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(authedHttp)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(VisitPassApi.class);
    }

    public static ApiClient init(Context context) {
        if (instance == null) {
            synchronized (ApiClient.class) {
                if (instance == null) {
                    instance = new ApiClient(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    public VisitPassApi get() {
        return api;
    }

    static final class CorrelationIdInterceptor implements Interceptor {
        @Override
        public Response intercept(Chain chain) throws IOException {
            okhttp3.Request request = chain.request().newBuilder()
                    .header("X-Correlation-ID", UUID.randomUUID().toString())
                    .build();
            return chain.proceed(request);
        }
    }

    private static final class RequestLogInterceptor implements Interceptor {
        @Override
        public Response intercept(Chain chain) throws IOException {
            okhttp3.Request request = chain.request();
            Response response = chain.proceed(request);
            Log.d(TAG, request.method() + " " + request.url().encodedPath()
                    + " -> " + response.code());
            return response;
        }
    }
}
