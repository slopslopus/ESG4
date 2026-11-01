package ru.mirea.visitpass.android.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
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

        setupSpinner(docType, new String[]{"Паспорт", "Водительское",
                "Военный билет", "Другое"});
        setupSpinner(status, new String[]{"Подана", "Выдана", "Завершена",
                "Отменена"});

        editId = getIntent()
                .getStringExtra(RequestListActivity.EXTRA_REQUEST_ID);

        Button save = findViewById(R.id.form_save);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submit();
            }
        });

        loadEmployees();
    }

    private void setupSpinner(Spinner spinner, String[] items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, items);
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private void loadEmployees() {
        if (Ui.dead(this)) {
            return;
        }
        ApiClient.init(this).get().listEmployees(Boolean.TRUE)
                .enqueue(new Callback<List<EmployeeResponse>>() {
                    @Override
                    public void onResponse(
                            Call<List<EmployeeResponse>> call,
                            Response<List<EmployeeResponse>> response) {
                        if (Ui.dead(RequestFormActivity.this)) {
                            return;
                        }
                        if (!response.isSuccessful()
                                || response.body() == null) {
                            ApiError error = ErrorParser.parse(response);
                            Ui.showError(RequestFormActivity.this, error);
                            return;
                        }
                        employees = response.body();
                        fillHosts();
                        if (editId != null) {
                            loadForEdit();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<List<EmployeeResponse>> call, Throwable t) {
                        if (Ui.dead(RequestFormActivity.this)) {
                            return;
                        }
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
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        host.setAdapter(adapter);
    }

    private void loadForEdit() {
        ApiClient.init(this).get().getRequest(editId)
                .enqueue(new Callback<RequestResponse>() {
                    @Override
                    public void onResponse(Call<RequestResponse> call,
                            Response<RequestResponse> response) {
                        if (Ui.dead(RequestFormActivity.this)) {
                            return;
                        }
                        if (!response.isSuccessful()
                                || response.body() == null) {
                            ApiError error = ErrorParser.parse(response);
                            Ui.showError(RequestFormActivity.this, error);
                            return;
                        }
                        fill(response.body());
                    }

                    @Override
                    public void onFailure(Call<RequestResponse> call,
                            Throwable t) {
                        if (Ui.dead(RequestFormActivity.this)) {
                            return;
                        }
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
            docType.setSelection(indexOfDoc(item.visitor.documentType));
        }
        selectHost(item.host != null ? item.host.id : null);
        purpose.setText(item.purpose);
        visitDate.setText(item.visitDate);
        timeFrom.setText(shortTime(item.timeFrom));
        timeTo.setText(shortTime(item.timeTo));
        status.setSelection(indexOfStatus(item.status));
        guestCount.setText(String.valueOf(item.guestCount));
        escort.setChecked(item.needsEscort);
        if (item.tags != null && !item.tags.isEmpty()) {
            tags.setText(TextUtils.join(", ", item.tags));
        }
    }

    private int indexOfDoc(String value) {
        if (value == null) {
            return 0;
        }
        for (int i = 0; i < DOC_VALUES.length; i++) {
            if (DOC_VALUES[i].equalsIgnoreCase(value)) {
                return i;
            }
        }
        return 0;
    }

    private int indexOfStatus(String value) {
        if (value == null) {
            return 0;
        }
        for (int i = 0; i < STATUS_VALUES.length; i++) {
            if (STATUS_VALUES[i].equalsIgnoreCase(value)) {
                return i;
            }
        }
        return 0;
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
        String name = fullName.getText().toString().trim();
        String doc = docNumber.getText().toString().trim();
        String hostId = host.getSelectedItemPosition() >= 0
                && host.getSelectedItemPosition() < employees.size()
                ? employees.get(host.getSelectedItemPosition()).id : "";
        String purp = purpose.getText().toString().trim();
        String date = visitDate.getText().toString().trim();
        String from = timeFrom.getText().toString().trim();
        String to = timeTo.getText().toString().trim();
        Integer guests = parseIntOrNull(guestCount.getText().toString());

        Map<String, String> errors = RequestValidator.validate(name, doc,
                hostId, purp, date, from, to, guests);
        if (!errors.isEmpty()) {
            StringBuilder msg = new StringBuilder();
            for (Map.Entry<String, String> e : errors.entrySet()) {
                msg.append(e.getKey()).append(": ").append(e.getValue())
                        .append("\n");
            }
            Ui.toast(this, msg.toString().trim());
            return;
        }

        Set<String> tagSet = parseTags(tags.getText().toString());
        String docValue = DOC_VALUES[docType.getSelectedItemPosition()];
        String statusValue = STATUS_VALUES[status.getSelectedItemPosition()];
        if (editId == null) {
            CreateRequestDto dto = new CreateRequestDto();
            dto.visitorFullName = name;
            dto.visitorDocumentType = docValue;
            dto.visitorDocumentNumber = doc;
            dto.hostEmployeeId = hostId;
            dto.purpose = purp;
            dto.visitDate = date;
            dto.timeFrom = from;
            dto.timeTo = to;
            dto.status = statusValue;
            dto.guestCount = guests;
            dto.needsEscort = escort.isChecked();
            dto.tags = tagSet;
            ApiClient.init(this).get().createRequest(dto)
                    .enqueue(saveCallback());
        } else {
            UpdateRequestDto dto = new UpdateRequestDto();
            dto.version = editVersion;
            dto.visitorFullName = name;
            dto.visitorDocumentType = docValue;
            dto.visitorDocumentNumber = doc;
            dto.hostEmployeeId = hostId;
            dto.purpose = purp;
            dto.visitDate = date;
            dto.timeFrom = from;
            dto.timeTo = to;
            dto.status = statusValue;
            dto.guestCount = guests;
            dto.needsEscort = escort.isChecked();
            dto.tags = tagSet;
            ApiClient.init(this).get().updateRequest(editId, dto)
                    .enqueue(saveCallback());
        }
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
        new AlertDialog.Builder(this)
                .setTitle(R.string.form_conflict_title)
                .setMessage(R.string.form_conflict_message)
                .setPositiveButton(android.R.string.ok,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                finish();
                            }
                        })
                .show();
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

    private static Integer parseIntOrNull(String raw) {
        try {
            return Integer.valueOf(raw.trim());
        } catch (Exception e) {
            return null;
        }
    }
}
