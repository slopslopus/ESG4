package ru.mirea.visitpass.android.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.util.List;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.Page;
import ru.mirea.visitpass.android.model.RequestResponse;
import ru.mirea.visitpass.android.model.UserDto;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ApiError;
import ru.mirea.visitpass.android.net.ErrorParser;
import ru.mirea.visitpass.android.security.SessionManager;
import ru.mirea.visitpass.android.ui.adapter.RequestAdapter;
import ru.mirea.visitpass.android.util.Ui;

public class RequestListActivity extends SessionAwareActivity
        implements RequestAdapter.Listener, RequestAdapter.SelectionListener,
        BulkDialog.Listener {

    public static final String EXTRA_REQUEST_ID =
            "ru.mirea.visitpass.REQUEST_ID";
    public static final String EXTRA_FILTER_Q = "ru.mirea.visitpass.F_Q";
    public static final String EXTRA_FILTER_STATUS =
            "ru.mirea.visitpass.F_STATUS";
    public static final String EXTRA_FILTER_ESCORT =
            "ru.mirea.visitpass.F_ESCORT";
    public static final String EXTRA_FILTER_RISK = "ru.mirea.visitpass.F_RISK";
    public static final String EXTRA_FILTER_TAG = "ru.mirea.visitpass.F_TAG";
    public static final String EXTRA_FILTER_ARCHIVED =
            "ru.mirea.visitpass.F_ARCHIVED";
    public static final String EXTRA_FILTER_MIN =
            "ru.mirea.visitpass.F_MIN";
    public static final String EXTRA_FILTER_MAX =
            "ru.mirea.visitpass.F_MAX";

    private static final String[] STATUS_VALUES =
            {"", "SUBMITTED", "ISSUED", "COMPLETED", "CANCELLED"};
    private static final String[] RISK_VALUES = {"", "LOW", "MEDIUM", "HIGH"};
    private static final String[] ARCHIVED_VALUES = {"active", "archived", "all"};
    private static final String[] SORT_VALUES = {"visitDate", "createdAt", "guestCount"};
    private static final String[] DIR_VALUES = {"asc", "desc"};
    private static final int PAGE_SIZE = 20;

    private RequestAdapter adapter;
    private SwipeRefreshLayout swipe;
    private TextView pageText;
    private int page;
    private int totalPages = 1;
    private long totalElements;

    private String fQ = "";
    private String fStatus = "";
    private Boolean fEscort;
    private String fRisk = "";
    private String fTag = "";
    private String fArchived = "active";
    private Integer fMinGuests;
    private Integer fMaxGuests;
    private String fSort = "visitDate";
    private String fDir = "asc";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_request_list);

        RecyclerView list = findViewById(R.id.request_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RequestAdapter(this);
        list.setAdapter(adapter);

        swipe = findViewById(R.id.request_swipe);
        swipe.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener() {
            @Override
            public void onRefresh() {
                load();
            }
        });

        pageText = findViewById(R.id.request_page_text);
        Button prev = findViewById(R.id.request_prev);
        Button next = findViewById(R.id.request_next);
        prev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (page > 0) {
                    page--;
                    load();
                }
            }
        });
        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (page + 1 < totalPages) {
                    page++;
                    load();
                }
            }
        });

        findViewById(R.id.request_filter).setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showFilterDialog();
                    }
                });

        Button csv = findViewById(R.id.request_csv);
        csv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openCsv();
            }
        });

        Button fab = findViewById(R.id.request_fab);
        if (canWrite()) {
            fab.setVisibility(View.VISIBLE);
            fab.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openCreate();
                }
            });
        } else {
            fab.setVisibility(View.GONE);
        }

        load();
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        getMenuInflater().inflate(R.menu.request_list_menu, menu);
        android.view.MenuItem create = menu.findItem(R.id.action_create);
        if (create != null) {
            create.setVisible(canWrite());
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_filter) {
            showFilterDialog();
            return true;
        }
        if (id == R.id.action_csv) {
            openCsv();
            return true;
        }
        if (id == R.id.action_create) {
            openCreate();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void openCreate() {
        startActivity(new Intent(RequestListActivity.this,
                RequestFormActivity.class));
    }

    private void openCsv() {
        Intent intent = new Intent(RequestListActivity.this,
                CsvActivity.class);
        intent.putExtra(EXTRA_FILTER_Q, fQ);
        intent.putExtra(EXTRA_FILTER_STATUS, fStatus);
        if (fEscort != null) {
            intent.putExtra(EXTRA_FILTER_ESCORT, fEscort);
        }
        intent.putExtra(EXTRA_FILTER_RISK, fRisk);
        intent.putExtra(EXTRA_FILTER_TAG, fTag);
        intent.putExtra(EXTRA_FILTER_ARCHIVED, fArchived);
        if (fMinGuests != null) {
            intent.putExtra(EXTRA_FILTER_MIN, fMinGuests);
        }
        if (fMaxGuests != null) {
            intent.putExtra(EXTRA_FILTER_MAX, fMaxGuests);
        }
        startActivity(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Ui.dead(this)) {
            return;
        }
        load();
    }

    @Override
    public void onOpen(RequestResponse item) {
        if (adapter.isSelectionMode()) {
            return;
        }
        Intent intent = new Intent(this, RequestCardActivity.class);
        intent.putExtra(EXTRA_REQUEST_ID, item.id);
        startActivity(intent);
    }

    @Override
    public void onToggleSelect(RequestResponse item) {
        if (!adapter.isSelectionMode()) {
            adapter.setSelectionMode(true);
        }
        if (item != null) {
            adapter.selectId(item.id);
        }
        renderSelectionBar();
    }

    @Override
    public void onSelectionChanged(java.util.List<String> ids) {
        renderSelectionBar();
    }

    @Override
    public void onBulkDone() {
        adapter.setSelectionMode(false);
        renderSelectionBar();
        load();
    }

    private android.widget.LinearLayout selectionBar;
    private TextView selectionText;

    private void renderSelectionBar() {
        if (selectionBar == null) {
            android.widget.LinearLayout root =
                    (android.widget.LinearLayout) findViewById(
                            R.id.request_filter).getParent();
            selectionBar = new android.widget.LinearLayout(this);
            selectionBar.setOrientation(
                    android.widget.LinearLayout.HORIZONTAL);
            selectionText = new TextView(this);
            android.widget.LinearLayout.LayoutParams textParams =
                    new android.widget.LinearLayout.LayoutParams(0,
                            android.widget.LinearLayout.LayoutParams
                                    .WRAP_CONTENT, 1f);
            selectionBar.addView(selectionText, textParams);
            Button bulk = new Button(this);
            bulk.setText(R.string.bulk_title);
            bulk.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    java.util.ArrayList<String> ids =
                            new java.util.ArrayList<>(
                                    adapter.getSelectedIds());
                    BulkDialog dialog = BulkDialog.newInstance(ids);
                    dialog.show(getSupportFragmentManager(), "bulk");
                }
            });
            Button cancel = new Button(this);
            cancel.setText(android.R.string.cancel);
            cancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    adapter.setSelectionMode(false);
                    renderSelectionBar();
                }
            });
            selectionBar.addView(bulk);
            selectionBar.addView(cancel);
            root.addView(selectionBar);
        }
        java.util.List<String> ids = adapter.getSelectedIds();
        selectionText.setText(getString(R.string.bulk_selected_fmt,
                ids.size()));
        selectionBar.setVisibility(
                adapter.isSelectionMode() ? View.VISIBLE : View.GONE);
    }

    private boolean canWrite() {
        UserDto user = SessionManager.get().getUser();
        if (user == null || user.roles == null) {
            return false;
        }
        for (String role : user.roles) {
            if ("OPERATOR".equalsIgnoreCase(role)
                    || "ADMIN".equalsIgnoreCase(role)) {
                return true;
            }
        }
        return false;
    }

    private void load() {
        if (Ui.dead(this)) {
            return;
        }
        swipe.setRefreshing(true);
        String q = fQ.isEmpty() ? null : fQ;
        String status = fStatus.isEmpty() ? null : fStatus;
        String risk = fRisk.isEmpty() ? null : fRisk;
        String tag = fTag.isEmpty() ? null : fTag;
        ApiClient.init(this).get().listRequests(q, null, status, fEscort,
                risk, tag, fArchived, fMinGuests, fMaxGuests, page, PAGE_SIZE,
                fSort, fDir).enqueue(new Callback<Page<RequestResponse>>() {
            @Override
            public void onResponse(Call<Page<RequestResponse>> call,
                    Response<Page<RequestResponse>> response) {
                if (Ui.dead(RequestListActivity.this)) {
                    return;
                }
                swipe.setRefreshing(false);
                if (!response.isSuccessful() || response.body() == null) {
                    ApiError error = ErrorParser.parse(response);
                    Ui.showError(RequestListActivity.this, error);
                    return;
                }
                Page<RequestResponse> data = response.body();
                totalPages = Math.max(1, data.totalPages);
                totalElements = data.totalElements;
                adapter.setItems(data.content);
                if (data.content == null || data.content.isEmpty()) {
                    Ui.toast(RequestListActivity.this,
                            getString(R.string.requests_empty_list));
                }
                if (!adapter.isSelectionMode()) {
                    renderSelectionBar();
                }
                renderPage();
            }

            @Override
            public void onFailure(Call<Page<RequestResponse>> call, Throwable t) {
                if (Ui.dead(RequestListActivity.this)) {
                    return;
                }
                swipe.setRefreshing(false);
                Ui.toast(RequestListActivity.this,
                        getString(R.string.requests_error_network));
            }
        });
    }

    private void renderPage() {
        String text = String.format(Locale.US,
                getString(R.string.requests_page_fmt), page + 1, totalPages,
                totalElements);
        if (!fRisk.isEmpty()) {
            text += "\n" + getString(R.string.requests_risk_note);
        }
        pageText.setText(text);
    }

    private void showFilterDialog() {
        View view = LayoutInflater.from(this)
                .inflate(R.layout.dialog_request_filter, null);
        final EditText q = view.findViewById(R.id.filter_q);
        final Spinner status = view.findViewById(R.id.filter_status);
        final CheckBox escort = view.findViewById(R.id.filter_escort);
        final Spinner risk = view.findViewById(R.id.filter_risk);
        final EditText tag = view.findViewById(R.id.filter_tag);
        final Spinner archived = view.findViewById(R.id.filter_archived);
        final EditText minGuests = view.findViewById(R.id.filter_min_guests);
        final EditText maxGuests = view.findViewById(R.id.filter_max_guests);
        final Spinner sort = view.findViewById(R.id.filter_sort);
        final Spinner dir = view.findViewById(R.id.filter_dir);

        q.setText(fQ);
        setupSpinner(status, statusRuItems());
        setupSpinner(risk, riskRuItems());
        setupSpinner(archived, new String[]{"Активные", "Архив", "Все"});
        setupSpinner(sort, new String[]{"Дата визита", "Создана", "Гости"});
        setupSpinner(dir, new String[]{"По возрастанию", "По убыванию"});
        status.setSelection(indexOf(STATUS_VALUES, fStatus, 0));
        escort.setChecked(fEscort != null && fEscort);
        risk.setSelection(indexOf(RISK_VALUES, fRisk, 0));
        tag.setText(fTag);
        if (fMinGuests != null) {
            minGuests.setText(String.valueOf(fMinGuests));
        }
        if (fMaxGuests != null) {
            maxGuests.setText(String.valueOf(fMaxGuests));
        }
        archived.setSelection(indexOf(ARCHIVED_VALUES, fArchived, 0));
        sort.setSelection(indexOf(SORT_VALUES, fSort, 0));
        dir.setSelection(indexOf(DIR_VALUES, fDir, 0));

        new AlertDialog.Builder(this)
                .setTitle(R.string.requests_filter_title)
                .setView(view)
                .setPositiveButton(R.string.requests_filter_apply,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                fQ = q.getText().toString().trim();
                                fStatus = STATUS_VALUES[status
                                        .getSelectedItemPosition()];
                                fEscort = escort.isChecked() ? Boolean.TRUE
                                        : null;
                                fRisk = RISK_VALUES[risk
                                        .getSelectedItemPosition()];
                                fTag = tag.getText().toString().trim();
                                fArchived = ARCHIVED_VALUES[archived
                                        .getSelectedItemPosition()];
                                fMinGuests = parseIntOrNull(minGuests);
                                fMaxGuests = parseIntOrNull(maxGuests);
                                fSort = SORT_VALUES[sort
                                        .getSelectedItemPosition()];
                                fDir = DIR_VALUES[dir.getSelectedItemPosition()];
                                page = 0;
                                load();
                            }
                        })
                .setNeutralButton(R.string.requests_filter_reset,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                fQ = "";
                                fStatus = "";
                                fEscort = null;
                                fRisk = "";
                                fTag = "";
                                fArchived = "active";
                                fMinGuests = null;
                                fMaxGuests = null;
                                fSort = "visitDate";
                                fDir = "asc";
                                page = 0;
                                load();
                            }
                        })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void setupSpinner(Spinner spinner, String[] items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, items);
        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private static int indexOf(String[] values, String current, int def) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(current)) {
                return i;
            }
        }
        return Math.min(def, values.length - 1);
    }

    private static Integer parseIntOrNull(EditText field) {
        String raw = field.getText().toString().trim();
        if (raw.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String[] statusRuItems() {
        return new String[]{"Все", statusRu("SUBMITTED"),
                statusRu("ISSUED"), statusRu("COMPLETED"),
                statusRu("CANCELLED")};
    }

    private static String[] riskRuItems() {
        return new String[]{"Все", "Низкий", "Средний", "Высокий"};
    }

    private static String statusRu(String status) {
        if (TextUtils.isEmpty(status)) {
            return "Все";
        }
        switch (status.toUpperCase(Locale.US)) {
            case "SUBMITTED":
                return "Подана";
            case "ISSUED":
                return "Выдана";
            case "COMPLETED":
                return "Завершена";
            case "CANCELLED":
                return "Отменена";
            default:
                return status;
        }
    }
}
