package ru.mirea.visitpass.android.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import ru.mirea.visitpass.android.security.SessionManager;
import ru.mirea.visitpass.android.util.Ui;

public abstract class SessionAwareActivity extends AppCompatActivity
        implements SessionManager.Listener {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager.get().addListener(this);
    }

    @Override
    protected void onDestroy() {
        SessionManager.get().removeListener(this);
        super.onDestroy();
    }

    @Override
    public void onSessionChanged() {
    }

    @Override
    public void onLoggedOut() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                SessionAwareActivity activity = SessionAwareActivity.this;
                if (Ui.dead(activity)) {
                    return;
                }
                Intent intent = new Intent(activity, LoginActivity.class);
                intent.putExtra(LoginActivity.EXTRA_RELOGIN, true);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                activity.startActivity(intent);
                activity.finish();
            }
        });
    }
}
