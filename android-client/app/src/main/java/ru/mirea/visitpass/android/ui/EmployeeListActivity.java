package ru.mirea.visitpass.android.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.EmployeeResponse;
import ru.mirea.visitpass.android.model.UserDto;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ApiError;
import ru.mirea.visitpass.android.net.ErrorParser;
import ru.mirea.visitpass.android.net.VisitPassApi;
import ru.mirea.visitpass.android.security.SessionManager;
import ru.mirea.visitpass.android.ui.adapter.EmployeeAdapter;
import ru.mirea.visitpass.android.util.Ui;

public class EmployeeListActivity extends SessionAwareActivity
        implements EmployeeAdapter.Listener {

    public static final String EXTRA_EMPLOYEE_ID =
            "ru.mirea.visitpass.EMPLOYEE_ID";

    private VisitPassApi api;
    private EmployeeAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_employee_list);
        api = ApiClient.init(this).get();

        RecyclerView list = findViewById(R.id.employees_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new EmployeeAdapter(this);
        list.setAdapter(adapter);

        Button create = findViewById(R.id.employees_create);
        if (isAdmin()) {
            create.setVisibility(View.VISIBLE);
            create.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    startActivity(new Intent(EmployeeListActivity.this,
                            EmployeeFormActivity.class));
                }
            });
        } else {
            create.setVisibility(View.GONE);
        }

        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    @Override
    public void onOpen(EmployeeResponse item) {
        Intent intent = new Intent(this, EmployeeFormActivity.class);
        intent.putExtra(EXTRA_EMPLOYEE_ID, item.id);
        startActivity(intent);
    }

    @Override
    public void onToggleActive(final EmployeeResponse item) {
        if (!isAdmin()) {
            return;
        }
        String action = item.active
                ? getString(R.string.employees_disable)
                : getString(R.string.employees_enable);
        new AlertDialog.Builder(this)
                .setTitle(item.fullName)
                .setMessage(action + "?")
                .setPositiveButton(android.R.string.ok,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                toggleActive(item);
                            }
                        })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void toggleActive(EmployeeResponse item) {
        if (Ui.dead(this)) {
            return;
        }
        Call<EmployeeResponse> call = item.active
                ? api.disableEmployee(item.id)
                : api.enableEmployee(item.id);
        call.enqueue(new Callback<EmployeeResponse>() {
            @Override
            public void onResponse(Call<EmployeeResponse> call,
                    Response<EmployeeResponse> response) {
                if (Ui.dead(EmployeeListActivity.this)) {
                    return;
                }
                if (!response.isSuccessful()) {
                    Ui.showError(EmployeeListActivity.this,
                            ErrorParser.parse(response));
                    return;
                }
                load();
            }

            @Override
            public void onFailure(Call<EmployeeResponse> call, Throwable t) {
                if (Ui.dead(EmployeeListActivity.this)) {
                    return;
                }
                Ui.toast(EmployeeListActivity.this,
                        getString(R.string.employees_error_network));
            }
        });
    }

    private void load() {
        if (Ui.dead(this)) {
            return;
        }
        api.listEmployees(null).enqueue(
                new Callback<List<EmployeeResponse>>() {
                    @Override
                    public void onResponse(
                            Call<List<EmployeeResponse>> call,
                            Response<List<EmployeeResponse>> response) {
                        if (Ui.dead(EmployeeListActivity.this)) {
                            return;
                        }
                        if (!response.isSuccessful()
                                || response.body() == null) {
                            ApiError error = ErrorParser.parse(response);
                            Ui.showError(EmployeeListActivity.this, error);
                            return;
                        }
                        adapter.setItems(response.body());
                        if (response.body().isEmpty()) {
                            Ui.toast(EmployeeListActivity.this,
                                    getString(R.string.employees_empty_list));
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<EmployeeResponse>> call, Throwable t) {
                        if (Ui.dead(EmployeeListActivity.this)) {
                            return;
                        }
                        Ui.toast(EmployeeListActivity.this,
                                getString(R.string.employees_error_network));
                    }
                });
    }

    private static boolean isAdmin() {
        UserDto user = SessionManager.get().getUser();
        if (user == null || user.roles == null) {
            return false;
        }
        for (String role : user.roles) {
            if ("ADMIN".equalsIgnoreCase(role)) {
                return true;
            }
        }
        return false;
    }
}
