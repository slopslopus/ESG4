package ru.mirea.visitpass.android.ui;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import ru.mirea.visitpass.android.net.UiCallback;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.AnalyticsResponse;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ApiError;
import ru.mirea.visitpass.android.util.Ui;

public class AnalyticsActivity extends SessionAwareActivity {

    private TextView totalText;
    private TextView activeText;
    private TextView archivedText;
    private TextView escortText;
    private TextView avgText;
    private LinearLayout byEmployeeBox;
    private LinearLayout byStatusBox;
    private LinearLayout byRiskBox;
    private TextView errorText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_analytics);

        totalText = findViewById(R.id.analytics_total);
        activeText = findViewById(R.id.analytics_active);
        archivedText = findViewById(R.id.analytics_archived);
        escortText = findViewById(R.id.analytics_escort);
        avgText = findViewById(R.id.analytics_avg);
        byEmployeeBox = findViewById(R.id.analytics_by_employee);
        byStatusBox = findViewById(R.id.analytics_by_status);
        byRiskBox = findViewById(R.id.analytics_by_risk);
        errorText = findViewById(R.id.analytics_error);

        load();
    }

    private void load() {
        if (Ui.dead(this)) {
            return;
        }
        ApiClient.init(this).get().analyticsSummary().enqueue(
                new UiCallback<AnalyticsResponse>(AnalyticsActivity.this) {
                    @Override
                    protected void onOk(AnalyticsResponse data) {
                        render(data);
                    }

                    @Override
                    protected void onApiError(ApiError error) {
                        showError(error != null ? error.message : null);
                    }

                    @Override
                    protected void onNetworkError(Throwable t) {
                        showError(getString(R.string.analytics_error_network));
                    }
                });
    }

    private void render(final AnalyticsResponse data) {
        runOnUiThread(() -> {
            totalText.setText(String.valueOf(data.total));
            activeText.setText(String.valueOf(data.active));
            archivedText.setText(String.valueOf(data.archived));
            escortText.setText(String.valueOf(data.escortCount));
            avgText.setText(String.format(Locale.US, "%.1f",
                    data.avgGuestCount));
            fillEmployee(data);
            fillMap(byStatusBox, sorted(data.byStatus), true);
            fillMap(byRiskBox, sorted(data.byRisk), false);
        });
    }

    private void fillEmployee(AnalyticsResponse data) {
        List<String> lines = new ArrayList<>();
        if (data.byEmployee != null) {
            for (AnalyticsResponse.EmployeeStat stat : data.byEmployee) {
                String name = stat.employeeName != null ? stat.employeeName : "-";
                lines.add(name + " — " + stat.count);
            }
        }
        fillRows(byEmployeeBox, lines);
    }

    private void fillMap(LinearLayout box, Map<String, Long> map, boolean status) {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Long> entry : sorted(map).entrySet()) {
            String label = status ? statusLabel(entry.getKey())
                    : riskLabel(entry.getKey());
            lines.add(label + " — " + entry.getValue());
        }
        fillRows(box, lines);
    }

    private void fillRows(LinearLayout box, List<String> lines) {
        box.removeAllViews();
        if (lines.isEmpty()) {
            box.addView(row(getString(R.string.analytics_empty)));
            return;
        }
        for (String line : lines) {
            box.addView(row(line));
        }
    }

    private static Map<String, Long> sorted(Map<String, Long> map) {
        if (map == null) {
            return new TreeMap<>();
        }
        return new TreeMap<>(map);
    }

    private String statusLabel(String key) {
        if (key == null) {
            return "-";
        }
        switch (key.toUpperCase(Locale.US)) {
            case "SUBMITTED":
                return getString(R.string.analytics_status_submitted);
            case "ISSUED":
                return getString(R.string.analytics_status_issued);
            case "CANCELLED":
                return getString(R.string.analytics_status_cancelled);
            case "COMPLETED":
                return getString(R.string.analytics_status_completed);
            default:
                return key;
        }
    }

    private String riskLabel(String key) {
        if (key == null) {
            return "-";
        }
        switch (key.toUpperCase(Locale.US)) {
            case "LOW":
                return getString(R.string.analytics_risk_low);
            case "MEDIUM":
                return getString(R.string.analytics_risk_medium);
            case "HIGH":
                return getString(R.string.analytics_risk_high);
            default:
                return key;
        }
    }

    private TextView row(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        return view;
    }

    private void showError(final String text) {
        runOnUiThread(() -> {
            errorText.setText(text == null ? "" : text);
        });
    }
}
