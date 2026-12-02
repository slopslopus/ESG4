package ru.mirea.visitpass.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import ru.mirea.visitpass.android.net.UiCallback;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.LoginRequest;
import ru.mirea.visitpass.android.model.LoginResponse;
import ru.mirea.visitpass.android.model.RefreshRequest;
import ru.mirea.visitpass.android.model.TokenResponse;
import ru.mirea.visitpass.android.model.UserDto;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ApiError;
import ru.mirea.visitpass.android.net.VisitPassApi;
import ru.mirea.visitpass.android.security.SessionManager;
import ru.mirea.visitpass.android.security.TokenStorage;
import ru.mirea.visitpass.android.util.Ui;

public class LoginActivity extends AppCompatActivity {

    public static final String EXTRA_RELOGIN = "ru.mirea.visitpass.RELOGIN";

    private View formView;
    private ProgressBar progress;
    private EditText emailInput;
    private EditText passwordInput;
    private TextView errorText;
    private TokenStorage storage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        ApiClient.init(this);
        storage = new TokenStorage(this);

        formView = findViewById(R.id.login_form);
        progress = findViewById(R.id.login_progress);
        emailInput = findViewById(R.id.login_email);
        passwordInput = findViewById(R.id.login_password);
        errorText = findViewById(R.id.login_error);
        Button loginButton = findViewById(R.id.login_button);
        loginButton.setOnClickListener(v -> doLogin());

        if (getIntent().getBooleanExtra(EXTRA_RELOGIN, false)) {
            Ui.toast(this, getString(R.string.login_relogin));
        }
        trySilentLogin();
    }

    private void setLoading(final boolean loading) {
        runOnUiThread(() -> {
            progress.setVisibility(loading ? View.VISIBLE : View.GONE);
            formView.setVisibility(loading ? View.GONE : View.VISIBLE);
        });
    }

    private void setError(final String text) {
        runOnUiThread(() -> {
            errorText.setText(text == null ? "" : text);
            errorText.setVisibility(
                    text == null || text.isEmpty() ? View.GONE : View.VISIBLE);
        });
    }

    private void trySilentLogin() {
        final String refresh;
        try {
            refresh = storage.load();
        } catch (TokenStorage.KeyLostException e) {
            storage.clear();
            SessionManager.get().wipe();
            return;
        } catch (Exception e) {
            return;
        }
        if (refresh == null || refresh.isEmpty()) {
            return;
        }
        setLoading(true);
        VisitPassApi api = ApiClient.init(this).get();
        api.refresh(new RefreshRequest(refresh)).enqueue(new UiCallback<TokenResponse>(LoginActivity.this) {
            @Override
            protected void onOk(TokenResponse tokens) {
                SessionManager.get().setAccess(tokens.accessToken);
                try {
                    storage.save(tokens.refreshToken);
                } catch (Exception e) {
                    wipeAndShowForm();
                    return;
                }
                loadMe();
            }

            @Override
            protected void onApiError(ApiError error) {
                wipeAndShowForm();
            }

            @Override
            protected void onNetworkError(Throwable t) {
                wipeAndShowForm();
            }
        });
    }
    private void wipeAndShowForm() {
        SessionManager.get().wipe();
        storage.clear();
        setLoading(false);
    }

    private void loadMe() {
        ApiClient.init(this).get().me().enqueue(new UiCallback<UserDto>(LoginActivity.this) {
            @Override
            protected void onOk(UserDto user) {
                SessionManager.get().setUser(user);
                setLoading(false);
                if (user.mustChangePassword) {
                    openForcedChangePassword();
                } else {
                    MainMenuActivity.start(LoginActivity.this, user);
                    finish();
                }
            }

            @Override
            protected void onApiError(ApiError error) {
                wipeAndShowForm();
            }

            @Override
            protected void onNetworkError(Throwable t) {
                wipeAndShowForm();
            }
        });
    }

    private void doLogin() {
        final String email = emailInput.getText().toString().trim();
        final String password = passwordInput.getText().toString();
        if (email.isEmpty() || password.isEmpty()) {
            setError(getString(R.string.login_empty));
            return;
        }
        setError(null);
        setLoading(true);
        ApiClient.init(this).get()
                .login(new LoginRequest(email, password))
                .enqueue(new UiCallback<LoginResponse>(LoginActivity.this) {
                    @Override
                    protected void onOk(LoginResponse body) {
                        SessionManager.get().setAccess(body.accessToken);
                        SessionManager.get().setUser(body.user);
                        try {
                            storage.save(body.refreshToken);
                        } catch (Exception e) {
                            setLoading(false);
                            setError(getString(R.string.login_error_generic));
                            return;
                        }
                        setLoading(false);
                        if (body.mustChangePassword
                                || (body.user != null && body.user.mustChangePassword)) {
                            openForcedChangePassword();
                        } else {
                            MainMenuActivity.start(LoginActivity.this, body.user);
                            finish();
                        }
                    }

                    @Override
                    protected void onApiError(ApiError error) {
                        setLoading(false);
                        int code = error != null ? error.status : 0;
                        if (code == 0 && error != null && error.message != null
                                && error.message.startsWith("HTTP ")) {
                            try {
                                code = Integer.parseInt(error.message.substring(5).trim());
                            } catch (NumberFormatException e) {
                            }
                        }
                        if (code == 401) {
                            setError(getString(R.string.login_error_bad_credentials));
                            return;
                        }
                        if (code == 423) {
                            setError(error.message != null
                                    ? error.message : getString(R.string.login_error_locked));
                            return;
                        }
                        setError(error != null && error.message != null
                                ? error.message : getString(R.string.login_error_generic));
                    }

                    @Override
                    protected void onNetworkError(Throwable t) {
                        setLoading(false);
                        setError(getString(R.string.login_error_network));
                    }
                });
    }

    private void openForcedChangePassword() {
        Intent intent = new Intent(this, ChangePasswordActivity.class);
        intent.putExtra(ChangePasswordActivity.EXTRA_FORCED, true);
        startActivity(intent);
        finish();
    }
}
