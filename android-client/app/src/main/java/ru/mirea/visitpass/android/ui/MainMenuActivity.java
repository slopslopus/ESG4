package ru.mirea.visitpass.android.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;


import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.RefreshRequest;
import ru.mirea.visitpass.android.model.UserDto;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.security.SessionManager;
import ru.mirea.visitpass.android.security.TokenStorage;
import ru.mirea.visitpass.android.util.Ui;

public class MainMenuActivity extends SessionAwareActivity {

    // Extras contract for Tasks 5+: authenticated user snapshot passed to menu.
    public static final String EXTRA_USER_ID = "ru.mirea.visitpass.USER_ID";
    public static final String EXTRA_USER_NAME = "ru.mirea.visitpass.USER_NAME";
    public static final String EXTRA_USER_EMAIL = "ru.mirea.visitpass.USER_EMAIL";
    public static final String EXTRA_USER_ROLES = "ru.mirea.visitpass.USER_ROLES";

    public static void start(Context context, UserDto user) {
        Intent intent = new Intent(context, MainMenuActivity.class);
        if (user != null) {
            intent.putExtra(EXTRA_USER_ID, user.id);
            intent.putExtra(EXTRA_USER_NAME, user.name);
            intent.putExtra(EXTRA_USER_EMAIL, user.email);
            if (user.roles != null) {
                intent.putStringArrayListExtra(EXTRA_USER_ROLES,
                        new ArrayList<>(user.roles));
            }
        }
        context.startActivity(intent);
    }

    private TokenStorage storage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_menu);
        storage = new TokenStorage(this);

        TextView userCard = findViewById(R.id.menu_user_card);
        userCard.setText(buildUserCard(getIntent()));

        final boolean isAdmin = hasAdminRole(getIntent()
                .getStringArrayListExtra(EXTRA_USER_ROLES));

        findViewById(R.id.menu_analytics).setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(MainMenuActivity.this,
                                AnalyticsActivity.class));
                    }
                });
        findViewById(R.id.menu_requests).setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(MainMenuActivity.this,
                                RequestListActivity.class));
                    }
                });
        findViewById(R.id.menu_employees).setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(MainMenuActivity.this,
                                EmployeeListActivity.class));
                    }
                });
        findViewById(R.id.menu_csv).setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(MainMenuActivity.this,
                                CsvActivity.class));
                    }
                });

        Button usersButton = findViewById(R.id.menu_users);
        Button auditButton = findViewById(R.id.menu_audit);
        if (isAdmin) {
            usersButton.setVisibility(View.VISIBLE);
            auditButton.setVisibility(View.VISIBLE);
            usersButton.setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            startActivity(new Intent(MainMenuActivity.this,
                                    UserListActivity.class));
                        }
                    });
            auditButton.setOnClickListener(
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            startActivity(new Intent(MainMenuActivity.this,
                                    AuditActivity.class));
                        }
                    });
        } else {
            usersButton.setVisibility(View.GONE);
            auditButton.setVisibility(View.GONE);
        }

        findViewById(R.id.menu_change_password).setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startActivity(new Intent(MainMenuActivity.this,
                                ChangePasswordActivity.class));
                    }
                });
        findViewById(R.id.menu_logout).setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        doLogout();
                    }
                });
    }

    private View.OnClickListener stubListener(final String text) {
        return new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Ui.toast(MainMenuActivity.this, text);
            }
        };
    }

    private static String buildUserCard(Intent intent) {
        String name = intent.getStringExtra(EXTRA_USER_NAME);
        String email = intent.getStringExtra(EXTRA_USER_EMAIL);
        List<String> roles = intent.getStringArrayListExtra(EXTRA_USER_ROLES);
        String roleText = roles == null || roles.isEmpty()
                ? "-" : TextUtils.join(", ", roles);
        return (name == null ? "-" : name) + "\n"
                + (email == null ? "-" : email) + "\n" + roleText;
    }

    private static boolean hasAdminRole(List<String> roles) {
        if (roles == null) {
            return false;
        }
        for (String role : roles) {
            if ("ADMIN".equalsIgnoreCase(role)) {
                return true;
            }
        }
        return false;
    }

    private void doLogout() {
        try {
            String refresh = storage.load();
            if (refresh != null && !refresh.isEmpty()) {
                ApiClient.init(this).get().logout(new RefreshRequest(refresh))
                        .enqueue(new Callback<Void>() {
                            @Override
                            public void onResponse(Call<Void> call,
                                    Response<Void> r) {
                                if (Ui.dead(MainMenuActivity.this)) {
                                    return;
                                }
                                finishLogout();
                            }

                            @Override
                            public void onFailure(Call<Void> call,
                                    Throwable t) {
                                if (Ui.dead(MainMenuActivity.this)) {
                                    return;
                                }
                                finishLogout();
                            }
                        });
                return;
            }
        } catch (Exception e) {
            // Best-effort: fall through to wipe.
        }
        finishLogout();
    }

    private void finishLogout() {
        SessionManager.get().wipe();
        storage.clear();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
