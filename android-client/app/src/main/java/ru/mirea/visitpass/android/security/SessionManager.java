package ru.mirea.visitpass.android.security;

import java.util.ArrayList;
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

    public void setAccess(String token) {
        synchronized (this) {
            accessToken = token;
        }
        fireSessionChanged();
    }

    public synchronized String getAccess() {
        return accessToken;
    }

    public void setUser(UserDto value) {
        synchronized (this) {
            user = value;
        }
        fireSessionChanged();
    }

    public synchronized UserDto getUser() {
        return user;
    }

    public void wipe() {
        synchronized (this) {
            accessToken = null;
            user = null;
        }
        fireLoggedOut();
    }

    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    private void fireSessionChanged() {
        for (Listener listener : new ArrayList<>(listeners)) {
            listener.onSessionChanged();
        }
    }

    private void fireLoggedOut() {
        for (Listener listener : new ArrayList<>(listeners)) {
            listener.onLoggedOut();
        }
    }
}
