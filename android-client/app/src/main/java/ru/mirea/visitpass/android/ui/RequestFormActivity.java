package ru.mirea.visitpass.android.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.CreateRequestDto;
import ru.mirea.visitpass.android.model.EmployeeResponse;
import ru.mirea.visitpass.android.model.RequestResponse;
import ru.mirea.visitpass.android.model.UpdateRequestDto;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ApiError;
import ru.mirea.visitpass.android.net.ErrorParser;
import ru.mirea.visitpass.android.net.UiCallback;
import ru.mirea.visitpass.android.util.RequestValidator;
import ru.mirea.visitpass.android.util.Ui;

public class RequestFormActivity extends SessionAwareActivity {

    private static final String[] STATUS_VALUES =
            {"SUBMITTED", "ISSUED", "COMPLETED", "CANCELLED"};
    private static final String[] DOC_VALUES =
            {"PASSPORT", "DRIVER_LICENSE", "MILITARY_ID", "OTHER"};

    private String editId;
    private long editVersion;
    private List<EmployeeResponse> employees = new ArrayList<>();

    private EditText fullName;
    private Spinner docType;
    private EditText docNumber;
    private Spinner host;
    private EditText purpose;
    private EditText visitDate;
    private EditText timeFrom;
    private EditText timeTo;
    private Spinner status;
    private EditText guestCount;
    private CheckBox escort;
    private EditText tags;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_request_form);

        fullName = findViewById(R.id.form_full_name);
        docType = findViewById(R.id.form_doc_type);
        docNumber = findViewById(R.id.form_doc_number);
        host = findViewById(R.id.form_host);
        purpose = findViewById(R.id.form_purpose);
        visitDate = findViewById(R.id.form_visit_date);
        timeFrom = findViewById(R.id.form_time_from);
        timeTo = findViewById(R.id.form_time_to);
        status = findViewById(R.id.form_status);
        guestCount = findViewById(R.id.form_guest_count);
        escort = findViewById(R.id.form_escort);
        tags = findViewById(R.id.form_tags);

        Forms.setup(this, docType, new String[]{"Паспорт", "Водительское",
                "Военный билет", "Другое"});
        Forms.setup(this, status, new String[]{"Подана", "Выдана", "Завершена",
                "Отменена"});

        editId = getIntent()
                .getStringExtra(RequestListActivity.EXTRA_REQUEST_ID);

        Button save = findViewById(R.id.form_save);
        save.setOnClickListener(v -> {
                submit();
            });

        loadEmployees();
    }

    private void loadEmployees() {
        if (Ui.dead(this)) {
            return;
        }
        ApiClient.init(this).get().listEmployees(Boolean.TRUE)
                .enqueue(new UiCallback<List<EmployeeResponse>>(
                        RequestFormActivity.this) {
                    @Override
                    protected void onOk(List<EmployeeResponse> data) {
                        employees = data;
                        fillHosts();
                        if (editId != null) {
                            loadForEdit();
                        }
                    }

                    @Override
                    protected void onNetworkError(Throwable t) {
                        Ui.toast(RequestFormActivity.this,
                                getString(R.string.form_error_network));
                    }
                });
    }

    private void fillHosts() {
        List<String> labels = new ArrayList<>();
        for (EmployeeResponse e : employees) {
            String name = e.fullName != null ? e.fullName : "-";
            String dept = e.department != null ? e.department : "-";
            labels.add(name + " (" + dept + ")");
        }
        Forms.setup(this, host, labels.toArray(new String[0]));
    }

    private void loadForEdit() {
        ApiClient.init(this).get().getRequest(editId)
                .enqueue(new UiCallback<RequestResponse>(
                        RequestFormActivity.this) {
                    @Override
                    protected void onOk(RequestResponse body) {
                        fill(body);
                    }

                    @Override
                    protected void onNetworkError(Throwable t) {
                        Ui.toast(RequestFormActivity.this,
                                getString(R.string.form_error_network));
                    }
                });
    }

    private void fill(RequestResponse item) {
        editVersion = item.version;
        if (item.visitor != null) {
            fullName.setText(item.visitor.fullName);
            docNumber.setText(item.visitor.documentNumber);
            docType.setSelection(Forms.indexOfIgnoreCase(DOC_VALUES,
                    item.visitor.documentType, 0));
        }
        selectHost(item.host != null ? item.host.id : null);
        purpose.setText(item.purpose);
        visitDate.setText(item.visitDate);
        timeFrom.setText(shortTime(item.timeFrom));
        timeTo.setText(shortTime(item.timeTo));
        status.setSelection(Forms.indexOfIgnoreCase(STATUS_VALUES, item.status, 0));
        guestCount.setText(String.valueOf(item.guestCount));
        escort.setChecked(item.needsEscort);
        if (item.tags != null && !item.tags.isEmpty()) {
            tags.setText(TextUtils.join(", ", item.tags));
        }
    }

    private void selectHost(String id) {
        if (id == null) {
            return;
        }
        for (int i = 0; i < employees.size(); i++) {
            if (id.equals(employees.get(i).id)) {
                host.setSelection(i);
                return;
            }
        }
    }

    private static String shortTime(String raw) {
        if (raw != null && raw.length() >= 5) {
            return raw.substring(0, 5);
        }
        return raw;
    }

    private void submit() {
        FormValues v = readForm();
        Map<String, String> errors = RequestValidator.validate(v.name, v.doc,
                v.hostId, v.purpose, v.date, v.from, v.to, v.guests);
        if (!errors.isEmpty()) {
            showValidationErrors(errors);
            return;
        }
        if (editId == null) {
            submitCreate(v);
        } else {
            submitUpdate(v);
        }
    }

    private FormValues readForm() {
        FormValues v = new FormValues();
        v.name = fullName.getText().toString().trim();
        v.doc = docNumber.getText().toString().trim();
        v.hostId = host.getSelectedItemPosition() >= 0
                && host.getSelectedItemPosition() < employees.size()
                ? employees.get(host.getSelectedItemPosition()).id : "";
        v.purpose = purpose.getText().toString().trim();
        v.date = visitDate.getText().toString().trim();
        v.from = timeFrom.getText().toString().trim();
        v.to = timeTo.getText().toString().trim();
        v.guests = Forms.parseIntOrNull(guestCount.getText().toString());
        v.tagSet = parseTags(tags.getText().toString());
        v.docValue = DOC_VALUES[docType.getSelectedItemPosition()];
        v.statusValue = STATUS_VALUES[status.getSelectedItemPosition()];
        v.escort = escort.isChecked();
        return v;
    }

    private void showValidationErrors(Map<String, String> errors) {
        StringBuilder msg = new StringBuilder();
        for (Map.Entry<String, String> e : errors.entrySet()) {
            msg.append(e.getKey()).append(": ").append(e.getValue())
                    .append("\n");
        }
        Ui.toast(this, msg.toString().trim());
    }

    private static final class FormValues {
        String name;
        String doc;
        String hostId;
        String purpose;
        String date;
        String from;
        String to;
        Integer guests;
        Set<String> tagSet;
        String docValue;
        String statusValue;
        boolean escort;
    }

    private void submitCreate(FormValues v) {
        CreateRequestDto dto = new CreateRequestDto();
        dto.visitorFullName = v.name;
        dto.visitorDocumentType = v.docValue;
        dto.visitorDocumentNumber = v.doc;
        dto.hostEmployeeId = v.hostId;
        dto.purpose = v.purpose;
        dto.visitDate = v.date;
        dto.timeFrom = v.from;
        dto.timeTo = v.to;
        dto.status = v.statusValue;
        dto.guestCount = v.guests;
        dto.needsEscort = v.escort;
        dto.tags = v.tagSet;
        ApiClient.init(this).get().createRequest(dto)
                .enqueue(saveCallback());
    }

    private void submitUpdate(FormValues v) {
        UpdateRequestDto dto = new UpdateRequestDto();
        dto.version = editVersion;
        dto.visitorFullName = v.name;
        dto.visitorDocumentType = v.docValue;
        dto.visitorDocumentNumber = v.doc;
        dto.hostEmployeeId = v.hostId;
        dto.purpose = v.purpose;
        dto.visitDate = v.date;
        dto.timeFrom = v.from;
        dto.timeTo = v.to;
        dto.status = v.statusValue;
        dto.guestCount = v.guests;
        dto.needsEscort = v.escort;
        dto.tags = v.tagSet;
        ApiClient.init(this).get().updateRequest(editId, dto)
                .enqueue(saveCallback());
    }

    private Callback<RequestResponse> saveCallback() {
        return new Callback<RequestResponse>() {
            @Override
            public void onResponse(Call<RequestResponse> call,
                    Response<RequestResponse> response) {
                if (Ui.dead(RequestFormActivity.this)) {
                    return;
                }
                if (response.code() == 409) {
                    showConflictDialog();
                    return;
                }
                if (!response.isSuccessful() || response.body() == null) {
                    ApiError error = ErrorParser.parse(response);
                    Ui.showError(RequestFormActivity.this, error);
                    return;
                }
                finish();
            }

            @Override
            public void onFailure(Call<RequestResponse> call, Throwable t) {
                if (Ui.dead(RequestFormActivity.this)) {
                    return;
                }
                Ui.toast(RequestFormActivity.this,
                        getString(R.string.form_error_network));
            }
        };
    }

    private void showConflictDialog() {
        Dialogs.confirm(this, R.string.form_conflict_title,
                R.string.form_conflict_message, android.R.string.ok,
                () -> finish());
    }

    static Set<String> parseTags(String raw) {
        Set<String> out = new LinkedHashSet<>();
        if (raw == null) {
            return out;
        }
        for (String part : raw.split(",")) {
            String norm = part.trim().toLowerCase();
            if (!norm.isEmpty()) {
                out.add(norm);
            }
        }
        return out;
    }
}
