package ru.mirea.visitpass.android.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.Page;
import ru.mirea.visitpass.android.model.ResetPasswordResponse;
import ru.mirea.visitpass.android.model.UserResponse;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ApiError;
import ru.mirea.visitpass.android.net.ErrorParser;
import ru.mirea.visitpass.android.net.UiCallback;
import ru.mirea.visitpass.android.net.VisitPassApi;
import ru.mirea.visitpass.android.ui.adapter.UserAdapter;
import ru.mirea.visitpass.android.util.Ui;

public class UserListActivity extends SessionAwareActivity
        implements UserAdapter.Listener {

    public static final String EXTRA_USER_ID =
            "ru.mirea.visitpass.USER_ID_FORM";

    private static final int PAGE_SIZE = 20;

    private VisitPassApi api;
    private UserAdapter adapter;
    private TextView pageText;
    private int page;
    private int totalPages = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_list);
        api = ApiClient.init(this).get();

        RecyclerView list = findViewById(R.id.users_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new UserAdapter(this);
        list.setAdapter(adapter);
        pageText = findViewById(R.id.users_page);

        findViewById(R.id.users_prev).setOnClickListener(
                v -> {
                        if (page > 0) {
                            page--;
                            load();
                        }
                    });
        findViewById(R.id.users_next).setOnClickListener(
                v -> {
                        if (page + 1 < totalPages) {
                            page++;
                            load();
                        }
                    });
        Button createButton = findViewById(R.id.users_create);
        createButton.setOnClickListener(v -> {
                startActivity(new Intent(UserListActivity.this,
                        UserFormActivity.class));
            });
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        if (Ui.dead(this)) {
            return;
        }
        api.listUsers(page, PAGE_SIZE, "email").enqueue(
                new UiCallback<Page<UserResponse>>(UserListActivity.this) {
                    @Override
                    protected void onOk(Page<UserResponse> body) {
                        render(body);
                    }

                    @Override
                    protected void onNetworkError(Throwable t) {
                        Ui.toast(UserListActivity.this,
                                getString(R.string.csv_network_error));
                    }
                });
    }

    private void render(final Page<UserResponse> data) {
        runOnUiThread(() -> {
                List<UserResponse> content = data.content;
                adapter.setItems(content);
                int shown = content == null ? 0 : content.size();
                totalPages = data.totalPages <= 0 ? 1 : data.totalPages;
                pageText.setText(getString(R.string.users_page,
                        page + 1, totalPages, data.totalElements));
                if (shown == 0) {
                    Ui.toast(UserListActivity.this,
                            getString(R.string.users_empty));
                }
            });
    }

    @Override
    public void onTap(UserResponse user) {
        startActivity(editIntent(user));
    }

    private Intent editIntent(UserResponse user) {
        Intent intent = new Intent(this, UserFormActivity.class);
        intent.putExtra(UserFormActivity.EXTRA_USER_ID, user.id);
        intent.putExtra(UserFormActivity.EXTRA_USER_EMAIL, user.email);
        intent.putExtra(UserFormActivity.EXTRA_USER_NAME, user.name);
        if (user.roles != null) {
            intent.putStringArrayListExtra(
                    UserFormActivity.EXTRA_USER_ROLES,
                    new java.util.ArrayList<String>(user.roles));
        }
        intent.putExtra(UserFormActivity.EXTRA_USER_ACTIVE, user.active);
        return intent;
    }

    @Override
    public void onLongPress(final UserResponse user) {
        Dialogs.confirm(this, getString(R.string.users_reset_title),
                getString(R.string.users_reset_confirm,
                        user.email == null ? "-" : user.email),
                R.string.users_reset_ok,
                () -> resetPassword(user.id));
    }

    private void resetPassword(String id) {
        if (Ui.dead(this)) {
            return;
        }
        api.resetPassword(id).enqueue(
                new Callback<ResetPasswordResponse>() {
                    @Override
                    public void onResponse(
                            Call<ResetPasswordResponse> call,
                            Response<ResetPasswordResponse> response) {
                        if (Ui.dead(UserListActivity.this)) {
                            return;
                        }
                        if (!response.isSuccessful()
                                || response.body() == null
                                || response.body().temporaryPassword
                                        == null) {
                            ApiError error = ErrorParser.parse(response);
                            Ui.showError(UserListActivity.this, error);
                            return;
                        }
                        showTemporaryPassword(
                                response.body().temporaryPassword);
                    }

                    @Override
                    public void onFailure(
                            Call<ResetPasswordResponse> call, Throwable t) {
                        if (Ui.dead(UserListActivity.this)) {
                            return;
                        }
                        Ui.toast(UserListActivity.this,
                                getString(R.string.csv_network_error));
                    }
                });
    }

    private void showTemporaryPassword(final String password) {
        Dialogs.showTemporaryPassword(this, password,
                () -> Ui.toast(UserListActivity.this,
                        getString(R.string.users_copied)),
                null);
    }
}
