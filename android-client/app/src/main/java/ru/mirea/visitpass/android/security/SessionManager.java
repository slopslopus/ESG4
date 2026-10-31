package ru.mirea.visitpass.android.security;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import ru.mirea.visitpass.android.model.UserDto;

public final class SessionManager {

    public interface Listener {
        void onSessionChanged();

        void onLoggedOut();
    }

    private static final SessionManager INSTANCE = new SessionManager();

    private String accessToken;
    private UserDto user;
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();

    private SessionManager() {
    }

    public static SessionManager get() {
        return INSTANCE;
    }

    public synchronized void setAccess(String token) {
        accessToken = token;
        fireSessionChanged();
    }

    public synchronized String getAccess() {
        return accessToken;
    }

    public synchronized void setUser(UserDto value) {
        user = value;
        fireSessionChanged();
    }

    public synchronized UserDto getUser() {
        return user;
    }

    public synchronized void wipe() {
        accessToken = null;
        user = null;
        fireLoggedOut();
    }

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    private void fireSessionChanged() {
        for (Listener listener : listeners) {
            listener.onSessionChanged();
        }
    }

    private void fireLoggedOut() {
        for (Listener listener : listeners) {
            listener.onLoggedOut();
        }
    }
}
