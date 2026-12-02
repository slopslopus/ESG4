package ru.mirea.visitpass.android.net;

import android.content.Context;

import java.io.IOException;

import okhttp3.Authenticator;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;
import retrofit2.Call;
import ru.mirea.visitpass.android.model.RefreshRequest;
import ru.mirea.visitpass.android.model.TokenResponse;
import ru.mirea.visitpass.android.security.SessionManager;
import ru.mirea.visitpass.android.security.TokenStorage;

public class RefreshAuthenticator implements Authenticator {

    private final SessionManager sessions;
    private final TokenStorage storage;
    private final VisitPassApi plainApi;

    public RefreshAuthenticator(SessionManager sessions, TokenStorage storage, VisitPassApi plainApi) {
        this.sessions = sessions;
        this.storage = storage;
        this.plainApi = plainApi;
    }

    public RefreshAuthenticator(Context context, VisitPassApi plainApi) {
        this(SessionManager.get(), new TokenStorage(context), plainApi);
    }

    @Override
    public synchronized Request authenticate(Route route, Response response) {
        if (responseCount(response) >= 2) {
            return null;
        }
        Request retry = retryWithCurrentToken(response);
        if (retry != null || staleTokenRetried(response)) {
            return retry;
        }
        TokenResponse tokens = refreshTokens();
        if (tokens == null) {
            return null;
        }
        return withBearer(response, tokens.accessToken);
    }

    private boolean staleTokenRetried(Response response) {
        return bearerOf(response.request()) != null;
    }

    private Request retryWithCurrentToken(Response response) {
        String requestToken = bearerOf(response.request());
        if (requestToken == null || requestToken.equals(sessions.getAccess())) {
            return null;
        }
        String current = sessions.getAccess();
        return current == null ? null : withBearer(response, current);
    }

    private TokenResponse refreshTokens() {
        String refresh = loadRefresh();
        if (refresh == null) {
            return null;
        }
        TokenResponse tokens = executeRefresh(refresh);
        if (tokens == null || tokens.accessToken == null) {
            wipe();
            return null;
        }
        sessions.setAccess(tokens.accessToken);
        if (!persistRefresh(tokens.refreshToken)) {
            return null;
        }
        return tokens;
    }

    private String loadRefresh() {
        try {
            String refresh = storage.load();
            if (refresh == null) {
                wipe();
            }
            return refresh;
        } catch (Exception e) {
            wipe();
            return null;
        }
    }

    private TokenResponse executeRefresh(String refresh) {
        try {
            Call<TokenResponse> call = plainApi.refresh(new RefreshRequest(refresh));
            retrofit2.Response<TokenResponse> result = call.execute();
            if (!result.isSuccessful()) {
                wipe();
                return null;
            }
            return result.body();
        } catch (IOException e) {
            wipe();
            return null;
        }
    }

    private boolean persistRefresh(String refreshToken) {
        if (refreshToken == null) {
            return true;
        }
        try {
            storage.save(refreshToken);
            return true;
        } catch (Exception e) {
            wipe();
            return false;
        }
    }

    private static Request withBearer(Response response, String token) {
        return response.request().newBuilder()
                .header("Authorization", "Bearer " + token)
                .build();
    }

    private void wipe() {
        sessions.wipe();
        try {
            storage.clear();
        } catch (Exception ignored) {
        }
    }

    private static String bearerOf(Request request) {
        String header = request.header("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring("Bearer ".length());
        }
        return null;
    }

    private static int responseCount(Response response) {
        int count = 1;
        Response prior = response.priorResponse();
        while (prior != null) {
            count++;
            prior = prior.priorResponse();
        }
        return count;
    }
}
