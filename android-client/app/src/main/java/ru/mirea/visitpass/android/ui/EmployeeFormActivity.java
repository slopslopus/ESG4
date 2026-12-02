package ru.mirea.visitpass.android.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;


import retrofit2.Call;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.EmployeeDto;
import ru.mirea.visitpass.android.model.EmployeeResponse;
import ru.mirea.visitpass.android.model.UserDto;
import ru.mirea.visitpass.android.security.SessionManager;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.UiCallback;
import ru.mirea.visitpass.android.net.VisitPassApi;
import ru.mirea.visitpass.android.util.Ui;

public class EmployeeFormActivity extends SessionAwareActivity {

    private static final String[] ROLES = {"SECURITY", "HR", "IT", "FINANCE",
            "SALES", "OTHER"};

    private VisitPassApi api;
    private String employeeId;
    private EditText fullName;
    private EditText department;
    private Spinner role;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_employee_form);
        api = ApiClient.init(this).get();
        employeeId = getIntent()
                .getStringExtra(EmployeeListActivity.EXTRA_EMPLOYEE_ID);

        fullName = findViewById(R.id.employee_full_name);
        department = findViewById(R.id.employee_department);
        role = findViewById(R.id.employee_role);

        ArrayAdapter<String> roleAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, ROLES);
        roleAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        role.setAdapter(roleAdapter);

        if (employeeId != null) {
            load();
        }
        Button save = findViewById(R.id.employee_save);
        if (!isAdmin()) {
            save.setVisibility(View.GONE);
            fullName.setEnabled(false);
            department.setEnabled(false);
            role.setEnabled(false);
            Ui.toast(this, getString(R.string.employees_admin_only));
        }
        save.setOnClickListener(v -> {
                save();
            });
    }

    private void load() {
        if (Ui.dead(this)) {
            return;
        }
        api.getEmployee(employeeId).enqueue(
                new UiCallback<EmployeeResponse>(EmployeeFormActivity.this) {
                    @Override
                    protected void onOk(EmployeeResponse item) {
                        fullName.setText(item.fullName);
                        department.setText(item.department);
                        role.setSelection(indexOf(item.role));
                    }

                    @Override
                    protected void onNetworkError(Throwable t) {
                        Ui.toast(EmployeeFormActivity.this,
                                getString(R.string.employees_error_network));
                    }
                });
    }

    private void save() {
        String name = fullName.getText().toString().trim();
        String dept = department.getText().toString().trim();
        if (name.length() < 2 || name.length() > 150
                || dept.length() < 2 || dept.length() > 100) {
            Ui.toast(this, getString(R.string.employees_error_validation));
            return;
        }
        EmployeeDto body = new EmployeeDto();
        body.fullName = name;
        body.department = dept;
        body.role = ROLES[role.getSelectedItemPosition()];
        Call<EmployeeResponse> call = employeeId == null
                ? api.createEmployee(body)
                : api.updateEmployee(employeeId, body);
        call.enqueue(new UiCallback<EmployeeResponse>(
                EmployeeFormActivity.this) {
            @Override
            protected void onOk(EmployeeResponse body) {
                finish();
            }

            @Override
            protected void onNetworkError(Throwable t) {
                Ui.toast(EmployeeFormActivity.this,
                        getString(R.string.employees_error_network));
            }
        });
    }

    private static int indexOf(String value) {
        if (value == null) {
            return 0;
        }
        for (int i = 0; i < ROLES.length; i++) {
            if (ROLES[i].equalsIgnoreCase(value)) {
                return i;
            }
        }
        return 0;
    }
    private static boolean isAdmin() {
        UserDto user = SessionManager.get().getUser();
        if (user == null || user.roles == null) {
            return false;
        }
        for (String r : user.roles) {
            if ("ADMIN".equalsIgnoreCase(r)) {
                return true;
            }
        }
        return false;
    }
}
