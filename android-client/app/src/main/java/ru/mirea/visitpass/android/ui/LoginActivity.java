package ru.mirea.visitpass.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.LoginRequest;
import ru.mirea.visitpass.android.model.LoginResponse;
import ru.mirea.visitpass.android.model.RefreshRequest;
import ru.mirea.visitpass.android.model.TokenResponse;
import ru.mirea.visitpass.android.model.UserDto;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ApiError;
import ru.mirea.visitpass.android.net.ErrorParser;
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
        loginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doLogin();
            }
        });

        if (getIntent().getBooleanExtra(EXTRA_RELOGIN, false)) {
            Ui.toast(this, getString(R.string.login_relogin));
        }
        trySilentLogin();
    }

    private void setLoading(final boolean loading) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                progress.setVisibility(loading ? View.VISIBLE : View.GONE);
                formView.setVisibility(loading ? View.GONE : View.VISIBLE);
            }
        });
    }

    private void setError(final String text) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                errorText.setText(text == null ? "" : text);
                errorText.setVisibility(
                        text == null || text.isEmpty() ? View.GONE : View.VISIBLE);
            }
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
        api.refresh(new RefreshRequest(refresh)).enqueue(new Callback<TokenResponse>() {
            @Override
            public void onResponse(Call<TokenResponse> call,
                                   Response<TokenResponse> response) {
                if (Ui.dead(LoginActivity.this)) {
                    return;
                }
                if (!response.isSuccessful() || response.body() == null) {
                    wipeAndShowForm();
                    return;
                }
                TokenResponse tokens = response.body();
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
            public void onFailure(Call<TokenResponse> call, Throwable t) {
                if (Ui.dead(LoginActivity.this)) {
                    return;
                }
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
        ApiClient.init(this).get().me().enqueue(new Callback<UserDto>() {
            @Override
            public void onResponse(Call<UserDto> call, Response<UserDto> response) {
                if (Ui.dead(LoginActivity.this)) {
                    return;
                }
                if (!response.isSuccessful() || response.body() == null) {
                    wipeAndShowForm();
                    return;
                }
                UserDto user = response.body();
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
            public void onFailure(Call<UserDto> call, Throwable t) {
                if (Ui.dead(LoginActivity.this)) {
                    return;
                }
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
                .enqueue(new Callback<LoginResponse>() {
                    @Override
                    public void onResponse(Call<LoginResponse> call,
                                           Response<LoginResponse> response) {
                        if (Ui.dead(LoginActivity.this)) {
                            return;
                        }
                        if (!response.isSuccessful() || response.body() == null) {
                            setLoading(false);
                            handleLoginError(response);
                            return;
                        }
                        LoginResponse body = response.body();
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
                    public void onFailure(Call<LoginResponse> call, Throwable t) {
                        if (Ui.dead(LoginActivity.this)) {
                            return;
                        }
                        setLoading(false);
                        setError(getString(R.string.login_error_network));
                    }
                });
    }

    private void handleLoginError(Response<LoginResponse> response) {
        ApiError error = ErrorParser.parse(response);
        if (response.code() == 401) {
            setError(getString(R.string.login_error_bad_credentials));
            return;
        }
        if (response.code() == 423) {
            setError(error.message != null
                    ? error.message : getString(R.string.login_error_locked));
            return;
        }
        setError(error.message != null
                ? error.message : getString(R.string.login_error_generic));
    }

    private void openForcedChangePassword() {
        Intent intent = new Intent(this, ChangePasswordActivity.class);
        intent.putExtra(ChangePasswordActivity.EXTRA_FORCED, true);
        startActivity(intent);
        finish();
    }
}
