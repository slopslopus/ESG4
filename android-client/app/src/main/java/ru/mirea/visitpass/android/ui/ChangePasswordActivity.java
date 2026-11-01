package ru.mirea.visitpass.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;


import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.ChangePasswordRequest;
import ru.mirea.visitpass.android.model.RefreshRequest;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ApiError;
import ru.mirea.visitpass.android.net.ErrorParser;
import ru.mirea.visitpass.android.security.PasswordPolicy;
import ru.mirea.visitpass.android.security.SessionManager;
import ru.mirea.visitpass.android.security.TokenStorage;
import ru.mirea.visitpass.android.util.Ui;

public class ChangePasswordActivity extends SessionAwareActivity {

    public static final String EXTRA_FORCED = "ru.mirea.visitpass.FORCED";

    private EditText oldInput;
    private EditText newInput;
    private EditText repeatInput;
    private TextView errorText;
    private ProgressBar progress;
    private View formView;
    private TokenStorage storage;
    private boolean forced;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_password);
        storage = new TokenStorage(this);
        forced = getIntent().getBooleanExtra(EXTRA_FORCED, false);

        formView = findViewById(R.id.change_form);
        progress = findViewById(R.id.change_progress);
        oldInput = findViewById(R.id.change_old);
        newInput = findViewById(R.id.change_new);
        repeatInput = findViewById(R.id.change_repeat);
        errorText = findViewById(R.id.change_error);
        Button submit = findViewById(R.id.change_button);
        submit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doChange();
            }
        });
    }

    @Override
    public void onBackPressed() {
        if (forced) {
            Ui.toast(this, getString(R.string.change_forced_block));
            return;
        }
        super.onBackPressed();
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

    private void doChange() {
        String oldPassword = oldInput.getText().toString();
        String newPassword = newInput.getText().toString();
        String repeat = repeatInput.getText().toString();
        if (!repeat.equals(newPassword)) {
            setError(getString(R.string.change_error_mismatch));
            return;
        }
        List<String> violations = PasswordPolicy.validate(newPassword);
        if (!violations.isEmpty()) {
            setError(getString(R.string.change_error_policy));
            return;
        }
        setError(null);
        setLoading(true);
        ApiClient.init(this).get()
                .changePassword(new ChangePasswordRequest(oldPassword, newPassword))
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        if (Ui.dead(ChangePasswordActivity.this)) {
                            return;
                        }
                        setLoading(false);
                        if (!response.isSuccessful()) {
                            ApiError error = ErrorParser.parse(response);
                            setError(error.message != null
                                    ? error.message
                                    : getString(R.string.change_error_generic));
                            return;
                        }
                        onSuccess();
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {
                        if (Ui.dead(ChangePasswordActivity.this)) {
                            return;
                        }
                        setLoading(false);
                        setError(getString(R.string.change_error_network));
                    }
                });
    }

    private void onSuccess() {
        bestEffortLogout();
        SessionManager.get().wipe();
        storage.clear();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.putExtra(LoginActivity.EXTRA_RELOGIN, true);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void bestEffortLogout() {
        try {
            String refresh = storage.load();
            if (refresh != null && !refresh.isEmpty()) {
                ApiClient.init(this).get()
                        .logout(new RefreshRequest(refresh)).enqueue(
                                new Callback<Void>() {
                                    @Override
                                    public void onResponse(Call<Void> call,
                                                           Response<Void> r) {
                                    }

                                    @Override
                                    public void onFailure(Call<Void> call,
                                                          Throwable t) {
                                    }
                                });
            }
        } catch (Exception e) {
            // Best-effort: ignore, wipe follows anyway.
        }
    }
}
