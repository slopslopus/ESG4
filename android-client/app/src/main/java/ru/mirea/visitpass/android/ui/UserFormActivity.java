package ru.mirea.visitpass.android.ui;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;


import java.util.HashSet;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.CreateUserDto;
import ru.mirea.visitpass.android.model.CreateUserResponse;
import ru.mirea.visitpass.android.model.UpdateUserDto;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ApiError;
import ru.mirea.visitpass.android.net.ErrorParser;
import ru.mirea.visitpass.android.net.VisitPassApi;
import ru.mirea.visitpass.android.util.Ui;

public class UserFormActivity extends SessionAwareActivity {

    private VisitPassApi api;
    private EditText emailInput;
    private EditText nameInput;
    private CheckBox viewerBox;
    private CheckBox operatorBox;
    private CheckBox adminBox;
    private CheckBox activeBox;
    private TextView activeLabel;
    private TextView errorText;
    private String userId;

    public static final String EXTRA_USER_ID =
            "ru.mirea.visitpass.USER_FORM_ID";
    public static final String EXTRA_USER_EMAIL =
            "ru.mirea.visitpass.USER_FORM_EMAIL";
    public static final String EXTRA_USER_NAME =
            "ru.mirea.visitpass.USER_FORM_NAME";
    public static final String EXTRA_USER_ROLES =
            "ru.mirea.visitpass.USER_FORM_ROLES";
    public static final String EXTRA_USER_ACTIVE =
            "ru.mirea.visitpass.USER_FORM_ACTIVE";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_form);
        api = ApiClient.init(this).get();

        emailInput = findViewById(R.id.user_form_email);
        nameInput = findViewById(R.id.user_form_name);
        viewerBox = findViewById(R.id.user_form_role_viewer);
        operatorBox = findViewById(R.id.user_form_role_operator);
        adminBox = findViewById(R.id.user_form_role_admin);
        activeBox = findViewById(R.id.user_form_active);
        activeLabel = findViewById(R.id.user_form_active_label);
        errorText = findViewById(R.id.user_form_error);

        userId = getIntent().getStringExtra(EXTRA_USER_ID);
        boolean editing = userId != null && !userId.isEmpty();
        if (editing) {
            String email = getIntent().getStringExtra(EXTRA_USER_EMAIL);
            String name = getIntent().getStringExtra(EXTRA_USER_NAME);
            emailInput.setText(email == null ? "" : email);
            nameInput.setText(name == null ? "" : name);
            java.util.ArrayList<String> roles = getIntent()
                    .getStringArrayListExtra(EXTRA_USER_ROLES);
            if (roles != null) {
                viewerBox.setChecked(roles.contains("VIEWER"));
                operatorBox.setChecked(roles.contains("OPERATOR"));
                adminBox.setChecked(roles.contains("ADMIN"));
            }
            activeBox.setChecked(getIntent().getBooleanExtra(
                    EXTRA_USER_ACTIVE, true));
        }
        activeBox.setVisibility(editing ? View.VISIBLE : View.GONE);
        activeLabel.setVisibility(editing ? View.VISIBLE : View.GONE);

        Button saveButton = findViewById(R.id.user_form_save);
        saveButton.setText(editing ? R.string.user_form_save_edit
                : R.string.user_form_save_create);
        saveButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
    }

    private void save() {
        final String email = emailInput.getText().toString().trim();
        final String name = nameInput.getText().toString().trim();
        final Set<String> roles = checkedRoles();
        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(name)
                || roles.isEmpty()) {
            errorText.setText(R.string.user_form_invalid);
            return;
        }
        errorText.setText("");
        if (userId == null || userId.isEmpty()) {
            CreateUserDto dto = new CreateUserDto();
            dto.email = email;
            dto.name = name;
            dto.roles = roles;
            api.createUser(dto).enqueue(
                    new Callback<CreateUserResponse>() {
                        @Override
                        public void onResponse(
                                Call<CreateUserResponse> call,
                                Response<CreateUserResponse> response) {
                            if (Ui.dead(UserFormActivity.this)) {
                                return;
                            }
                            if (!response.isSuccessful()
                                    || response.body() == null) {
                                ApiError error =
                                        ErrorParser.parse(response);
                                Ui.showError(UserFormActivity.this,
                                        error);
                                return;
                            }
                            showTemporaryPassword(
                                    response.body().temporaryPassword);
                        }

                        @Override
                        public void onFailure(
                                Call<CreateUserResponse> call,
                                Throwable t) {
                            if (Ui.dead(UserFormActivity.this)) {
                                return;
                            }
                            Ui.toast(UserFormActivity.this, getString(
                                    R.string.csv_network_error));
                        }
                    });
        } else {
            UpdateUserDto dto = new UpdateUserDto();
            dto.email = email;
            dto.name = name;
            dto.roles = roles;
            dto.active = activeBox.isChecked();
            api.updateUser(userId, dto).enqueue(
                    new Callback<ru.mirea.visitpass.android.model
                            .UserResponse>() {
                        @Override
                        public void onResponse(
                                Call<ru.mirea.visitpass.android.model
                                        .UserResponse> call,
                                Response<ru.mirea.visitpass.android.model
                                        .UserResponse> response) {
                            if (Ui.dead(UserFormActivity.this)) {
                                return;
                            }
                            if (!response.isSuccessful()) {
                                ApiError error =
                                        ErrorParser.parse(response);
                                Ui.showError(UserFormActivity.this,
                                        error);
                                return;
                            }
                            Ui.toast(UserFormActivity.this, getString(
                                    R.string.user_form_saved));
                            finish();
                        }

                        @Override
                        public void onFailure(
                                Call<ru.mirea.visitpass.android.model
                                        .UserResponse> call,
                                Throwable t) {
                            if (Ui.dead(UserFormActivity.this)) {
                                return;
                            }
                            Ui.toast(UserFormActivity.this, getString(
                                    R.string.csv_network_error));
                        }
                    });
        }
    }

    private Set<String> checkedRoles() {
        Set<String> roles = new HashSet<String>();
        if (viewerBox.isChecked()) {
            roles.add("VIEWER");
        }
        if (operatorBox.isChecked()) {
            roles.add("OPERATOR");
        }
        if (adminBox.isChecked()) {
            roles.add("ADMIN");
        }
        return roles;
    }

    private void showTemporaryPassword(final String password) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                new AlertDialog.Builder(UserFormActivity.this)
                        .setTitle(R.string.users_temp_title)
                        .setMessage(password == null ? "-"
                                : password)
                        .setPositiveButton(R.string.users_copy,
                                new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(
                                            DialogInterface dialog,
                                            int which) {
                                        ClipboardManager clipboard =
                                                (ClipboardManager)
                                                        getSystemService(
                                                                Context
                                                                .CLIPBOARD_SERVICE);
                                        clipboard.setPrimaryClip(
                                                ClipData.newPlainText(
                                                        "password",
                                                        password));
                                        finish();
                                    }
                                })
                        .setNegativeButton(android.R.string.cancel,
                                new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(
                                            DialogInterface dialog,
                                            int which) {
                                        finish();
                                    }
                                })
                        .show();
            }
        });
    }
}
