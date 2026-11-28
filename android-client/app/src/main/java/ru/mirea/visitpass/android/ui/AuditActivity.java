package ru.mirea.visitpass.android.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.AuditEventDto;
import ru.mirea.visitpass.android.model.Page;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ApiError;
import ru.mirea.visitpass.android.net.ErrorParser;
import ru.mirea.visitpass.android.net.VisitPassApi;
import ru.mirea.visitpass.android.ui.adapter.AuditAdapter;
import ru.mirea.visitpass.android.util.Ui;

public class AuditActivity extends SessionAwareActivity {

    private static final int PAGE_SIZE = 20;
    private static final String[] TYPES = {
            "", "AUTH_LOGIN", "AUTH_LOGOUT", "REQUEST_CREATED",
            "REQUEST_UPDATED", "REQUEST_ARCHIVED", "REQUEST_RESTORED",
            "REQUEST_DELETED", "USER_CREATED", "USER_UPDATED",
            "USER_PASSWORD_RESET", "IMPORT_APPLIED"
    };

    private VisitPassApi api;
    private AuditAdapter adapter;
    private EditText queryInput;
    private Spinner typeSpinner;
    private Spinner sortSpinner;
    private TextView pageText;
    private int page;
    private int totalPages = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_audit);
        api = ApiClient.init(this).get();

        queryInput = findViewById(R.id.audit_query);
        typeSpinner = findViewById(R.id.audit_type);
        sortSpinner = findViewById(R.id.audit_sort);
        pageText = findViewById(R.id.audit_page);

        typeSpinner.setAdapter(simpleAdapter(TYPES));
        sortSpinner.setAdapter(simpleAdapter(new String[]{
                "createdAt,desc", "createdAt,asc"}));

        RecyclerView list = findViewById(R.id.audit_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AuditAdapter();
        list.setAdapter(adapter);

        findViewById(R.id.audit_search).setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        page = 0;
                        load();
                    }
                });
        findViewById(R.id.audit_prev).setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (page > 0) {
                            page--;
                            load();
                        }
                    }
                });
        findViewById(R.id.audit_next).setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (page + 1 < totalPages) {
                            page++;
                            load();
                        }
                    }
                });
        load();
    }

    private ArrayAdapter<String> simpleAdapter(String[] values) {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }

    private void load() {
        if (Ui.dead(this)) {
            return;
        }
        String q = queryInput.getText().toString().trim();
        String type = (String) typeSpinner.getSelectedItem();
        String sortValue = (String) sortSpinner.getSelectedItem();
        String sort = "createdAt";
        String dir = "desc";
        if (sortValue != null && sortValue.contains(",")) {
            String[] parts = sortValue.split(",", 2);
            sort = parts[0];
            dir = parts[1];
        }
        api.audit(q.isEmpty() ? null : q,
                type == null || type.isEmpty() ? null : type,
                page, PAGE_SIZE, sort, dir).enqueue(
                new Callback<Page<AuditEventDto>>() {
                    @Override
                    public void onResponse(
                            Call<Page<AuditEventDto>> call,
                            Response<Page<AuditEventDto>> response) {
                        if (Ui.dead(AuditActivity.this)) {
                            return;
                        }
                        if (!response.isSuccessful()
                                || response.body() == null) {
                            ApiError error = ErrorParser.parse(response);
                            Ui.showError(AuditActivity.this, error);
                            return;
                        }
                        render(response.body());
                    }

                    @Override
                    public void onFailure(
                            Call<Page<AuditEventDto>> call, Throwable t) {
                        if (Ui.dead(AuditActivity.this)) {
                            return;
                        }
                        Ui.toast(AuditActivity.this,
                                getString(R.string.csv_network_error));
                    }
                });
    }

    private void render(final Page<AuditEventDto> data) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                List<AuditEventDto> content = data.content;
                adapter.setItems(content);
                totalPages = data.totalPages <= 0 ? 1 : data.totalPages;
                pageText.setText(getString(R.string.users_page,
                        page + 1, totalPages, data.totalElements));
                if (content == null || content.isEmpty()) {
                    Ui.toast(AuditActivity.this,
                            getString(R.string.audit_empty));
                }
            }
        });
    }
}
