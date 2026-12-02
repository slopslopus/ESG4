package ru.mirea.visitpass.android.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import retrofit2.Call;
import ru.mirea.visitpass.android.net.UiCallback;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.EmployeeResponse;
import ru.mirea.visitpass.android.model.UserDto;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.UiCallback;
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
            create.setOnClickListener(v -> {
                    startActivity(new Intent(EmployeeListActivity.this,
                            EmployeeFormActivity.class));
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
                        (d, w) -> {
                                toggleActive(item);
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
        call.enqueue(new UiCallback<EmployeeResponse>(
                EmployeeListActivity.this) {
            @Override
            protected void onOk(EmployeeResponse body) {
                load();
            }

            @Override
            protected void onNetworkError(Throwable t) {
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
                new UiCallback<List<EmployeeResponse>>(
                        EmployeeListActivity.this) {
                    @Override
                    protected void onOk(List<EmployeeResponse> data) {
                        adapter.setItems(data);
                        if (data.isEmpty()) {
                            Ui.toast(EmployeeListActivity.this,
                                    getString(
                                            R.string.employees_empty_list));
                        }
                    }

                    @Override
                    protected void onNetworkError(Throwable t) {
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
