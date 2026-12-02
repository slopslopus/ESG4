package ru.mirea.visitpass.android.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.util.Locale;

import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.Page;
import ru.mirea.visitpass.android.model.RequestResponse;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ApiError;
import ru.mirea.visitpass.android.net.UiCallback;
import ru.mirea.visitpass.android.ui.adapter.RequestAdapter;
import ru.mirea.visitpass.android.util.Ui;
import ru.mirea.visitpass.android.util.UiFormat;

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
        bindList();
        bindPaging();
        bindActions();
        load();
    }

    private void bindList() {
        RecyclerView list = findViewById(R.id.request_list);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RequestAdapter(this);
        list.setAdapter(adapter);
        swipe = findViewById(R.id.request_swipe);
        swipe.setOnRefreshListener(() -> {
                load();
            });
    }

    private void bindPaging() {
        pageText = findViewById(R.id.request_page_text);
        Button prev = findViewById(R.id.request_prev);
        Button next = findViewById(R.id.request_next);
        prev.setOnClickListener(v -> {
                if (page > 0) {
                    page--;
                    load();
                }
            });
        next.setOnClickListener(v -> {
                if (page + 1 < totalPages) {
                    page++;
                    load();
                }
            });
    }

    private void bindActions() {
        findViewById(R.id.request_filter).setOnClickListener(
                v -> {
                        showFilterDialog();
                    });
        findViewById(R.id.request_csv).setOnClickListener(v -> {
                openCsv();
            });
        Button fab = findViewById(R.id.request_fab);
        if (canWrite()) {
            fab.setVisibility(View.VISIBLE);
            fab.setOnClickListener(v -> {
                    openCreate();
                });
        } else {
            fab.setVisibility(View.GONE);
        }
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
        writeCsvExtras(intent);
        startActivity(intent);
    }

    private void writeCsvExtras(Intent intent) {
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
        ensureSelectionBar();
        java.util.List<String> ids = adapter.getSelectedIds();
        selectionText.setText(getString(R.string.bulk_selected_fmt,
                ids.size()));
        selectionBar.setVisibility(
                adapter.isSelectionMode() ? View.VISIBLE : View.GONE);
    }

    private void ensureSelectionBar() {
        if (selectionBar != null) {
            return;
        }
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
        bulk.setOnClickListener(v -> showBulkDialog());
        Button cancel = new Button(this);
        cancel.setText(android.R.string.cancel);
        cancel.setOnClickListener(v -> {
                adapter.setSelectionMode(false);
                renderSelectionBar();
            });
        selectionBar.addView(bulk);
        selectionBar.addView(cancel);
        root.addView(selectionBar);
    }

    private void showBulkDialog() {
        java.util.ArrayList<String> ids = new java.util.ArrayList<>(
                adapter.getSelectedIds());
        BulkDialog.newInstance(ids).show(getSupportFragmentManager(), "bulk");
    }

    private boolean canWrite() {
        return Roles.canWrite(
                ru.mirea.visitpass.android.security.SessionManager.get().getUser());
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
                fSort, fDir).enqueue(new UiCallback<Page<RequestResponse>>(
                RequestListActivity.this) {
            @Override
            protected void onOk(Page<RequestResponse> data) {
                swipe.setRefreshing(false);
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
            protected void onApiError(ApiError error) {
                swipe.setRefreshing(false);
                super.onApiError(error);
            }

            @Override
            protected void onNetworkError(Throwable t) {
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
        final FilterViews f = new FilterViews(view);
        bindFilterViews(f);
        new AlertDialog.Builder(this)
                .setTitle(R.string.requests_filter_title)
                .setView(view)
                .setPositiveButton(R.string.requests_filter_apply,
                        (d, w) -> {
                                collectFilters(f);
                                page = 0;
                                load();
                            })
                .setNeutralButton(R.string.requests_filter_reset,
                        (d, w) -> {
                                resetFilters();
                                page = 0;
                                load();
                            })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void bindFilterViews(FilterViews f) {
        f.q.setText(fQ);
        Forms.setup(this, f.status, statusRuItems());
        Forms.setup(this, f.risk, riskRuItems());
        Forms.setup(this, f.archived, new String[]{"Активные", "Архив", "Все"});
        Forms.setup(this, f.sort, new String[]{"Дата визита", "Создана", "Гости"});
        Forms.setup(this, f.dir, new String[]{"По возрастанию", "По убыванию"});
        f.status.setSelection(Forms.indexOf(STATUS_VALUES, fStatus, 0));
        f.escort.setChecked(fEscort != null && fEscort);
        f.risk.setSelection(Forms.indexOf(RISK_VALUES, fRisk, 0));
        f.tag.setText(fTag);
        if (fMinGuests != null) {
            f.minGuests.setText(String.valueOf(fMinGuests));
        }
        if (fMaxGuests != null) {
            f.maxGuests.setText(String.valueOf(fMaxGuests));
        }
        f.archived.setSelection(Forms.indexOf(ARCHIVED_VALUES, fArchived, 0));
        f.sort.setSelection(Forms.indexOf(SORT_VALUES, fSort, 0));
        f.dir.setSelection(Forms.indexOf(DIR_VALUES, fDir, 0));
    }

    private void collectFilters(FilterViews f) {
        fQ = f.q.getText().toString().trim();
        fStatus = STATUS_VALUES[f.status.getSelectedItemPosition()];
        fEscort = f.escort.isChecked() ? Boolean.TRUE : null;
        fRisk = RISK_VALUES[f.risk.getSelectedItemPosition()];
        fTag = f.tag.getText().toString().trim();
        fArchived = ARCHIVED_VALUES[f.archived.getSelectedItemPosition()];
        fMinGuests = Forms.parseIntOrNull(f.minGuests);
        fMaxGuests = Forms.parseIntOrNull(f.maxGuests);
        fSort = SORT_VALUES[f.sort.getSelectedItemPosition()];
        fDir = DIR_VALUES[f.dir.getSelectedItemPosition()];
    }

    private void resetFilters() {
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
    }

    private static final class FilterViews {
        final EditText q;
        final Spinner status;
        final CheckBox escort;
        final Spinner risk;
        final EditText tag;
        final Spinner archived;
        final EditText minGuests;
        final EditText maxGuests;
        final Spinner sort;
        final Spinner dir;

        FilterViews(View view) {
            q = view.findViewById(R.id.filter_q);
            status = view.findViewById(R.id.filter_status);
            escort = view.findViewById(R.id.filter_escort);
            risk = view.findViewById(R.id.filter_risk);
            tag = view.findViewById(R.id.filter_tag);
            archived = view.findViewById(R.id.filter_archived);
            minGuests = view.findViewById(R.id.filter_min_guests);
            maxGuests = view.findViewById(R.id.filter_max_guests);
            sort = view.findViewById(R.id.filter_sort);
            dir = view.findViewById(R.id.filter_dir);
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
        return UiFormat.statusRu(status);
    }
}
