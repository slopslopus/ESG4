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
        String requestToken = bearerOf(response.request());
        if (requestToken != null && !requestToken.equals(sessions.getAccess())) {
            String current = sessions.getAccess();
            if (current == null) {
                return null;
            }
            return response.request().newBuilder()
                    .header("Authorization", "Bearer " + current)
                    .build();
        }
        String refresh;
        try {
            refresh = storage.load();
        } catch (TokenStorage.KeyLostException e) {
            wipe();
            return null;
        } catch (Exception e) {
            wipe();
            return null;
        }
        if (refresh == null) {
            wipe();
            return null;
        }
        TokenResponse tokens;
        try {
            Call<TokenResponse> call = plainApi.refresh(new RefreshRequest(refresh));
            retrofit2.Response<TokenResponse> result = call.execute();
            if (!result.isSuccessful() || result.body() == null
                    || result.body().accessToken == null) {
                wipe();
                return null;
            }
            tokens = result.body();
        } catch (IOException e) {
            wipe();
            return null;
        }
        sessions.setAccess(tokens.accessToken);
        try {
            if (tokens.refreshToken != null) {
                storage.save(tokens.refreshToken);
            }
        } catch (Exception e) {
            wipe();
            return null;
        }
        return response.request().newBuilder()
                .header("Authorization", "Bearer " + tokens.accessToken)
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
