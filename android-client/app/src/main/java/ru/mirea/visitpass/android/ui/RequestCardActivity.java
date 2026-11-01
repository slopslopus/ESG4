package ru.mirea.visitpass.android.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.RequestResponse;
import ru.mirea.visitpass.android.model.UserDto;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ApiError;
import ru.mirea.visitpass.android.net.ErrorParser;
import ru.mirea.visitpass.android.security.SessionManager;
import ru.mirea.visitpass.android.util.Ui;

public class RequestCardActivity extends AppCompatActivity {

    private String requestId;
    private RequestResponse current;
    private TextView body;
    private Button editButton;
    private Button archiveButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_request_card);

        requestId = getIntent()
                .getStringExtra(RequestListActivity.EXTRA_REQUEST_ID);
        body = findViewById(R.id.card_body);
        editButton = findViewById(R.id.card_edit);
        archiveButton = findViewById(R.id.card_archive);

        editButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(RequestCardActivity.this,
                        RequestFormActivity.class);
                intent.putExtra(RequestListActivity.EXTRA_REQUEST_ID,
                        requestId);
                startActivity(intent);
            }
        });
        archiveButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleArchive();
            }
        });

        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        ApiClient.init(this).get().getRequest(requestId)
                .enqueue(new Callback<RequestResponse>() {
                    @Override
                    public void onResponse(Call<RequestResponse> call,
                            Response<RequestResponse> response) {
                        if (!response.isSuccessful()
                                || response.body() == null) {
                            ApiError error = ErrorParser.parse(response);
                            Ui.showError(RequestCardActivity.this, error);
                            return;
                        }
                        current = response.body();
                        render();
                    }

                    @Override
                    public void onFailure(Call<RequestResponse> call,
                            Throwable t) {
                        Ui.toast(RequestCardActivity.this,
                                getString(R.string.card_error_network));
                    }
                });
    }

    private void render() {
        final RequestResponse item = current;
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                body.setText(format(item));
                boolean canWrite = canWrite();
                editButton.setVisibility(canWrite ? View.VISIBLE : View.GONE);
                archiveButton.setVisibility(
                        canWrite ? View.VISIBLE : View.GONE);
                archiveButton.setText(item.archived
                        ? R.string.card_restore : R.string.card_archive);
            }
        });
    }

    private void toggleArchive() {
        if (current == null) {
            return;
        }
        Call<RequestResponse> call = current.archived
                ? ApiClient.init(this).get().restoreRequest(requestId)
                : ApiClient.init(this).get().archiveRequest(requestId);
        call.enqueue(new Callback<RequestResponse>() {
            @Override
            public void onResponse(Call<RequestResponse> call,
                    Response<RequestResponse> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    ApiError error = ErrorParser.parse(response);
                    if (response.code() == 409) {
                        showStaleDialog();
                        return;
                    }
                    Ui.showError(RequestCardActivity.this, error);
                    return;
                }
                current = response.body();
                render();
            }

            @Override
            public void onFailure(Call<RequestResponse> call, Throwable t) {
                Ui.toast(RequestCardActivity.this,
                        getString(R.string.card_error_network));
            }
        });
    }

    private void showStaleDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.card_stale_title)
                .setMessage(R.string.card_stale_message)
                .setPositiveButton(R.string.card_stale_refresh,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                load();
                            }
                        })
                .show();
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

    private static String format(RequestResponse item) {
        StringBuilder out = new StringBuilder();
        line(out, "Код", item.requestCode);
        line(out, "Посетитель", item.visitor != null
                ? item.visitor.fullName : null);
        line(out, "Документ", item.visitor != null
                ? item.visitor.documentType + " " + item.visitor.documentNumber
                : null);
        line(out, "Сотрудник", item.host != null
                ? item.host.fullName + " (" + item.host.department + ")" : null);
        line(out, "Цель", item.purpose);
        line(out, "Дата", item.visitDate);
        line(out, "Время", item.timeFrom + "–" + item.timeTo);
        line(out, "Статус", statusRu(item.status));
        line(out, "Пропуск", item.passNumber);
        line(out, "Прибыл", item.arrivedAt);
        line(out, "Ушёл", item.leftAt);
        line(out, "Гости", String.valueOf(item.guestCount));
        line(out, "Сопровождение", item.needsEscort ? "Да" : "Нет");
        line(out, "Теги", item.tags == null || item.tags.isEmpty() ? null
                : TextUtils.join(", ", item.tags));
        line(out, "Риск", riskRu(item.risk));
        line(out, "Архив", item.archived ? "Да" : "Нет");
        line(out, "Создана", item.createdAt);
        line(out, "Обновлена", item.updatedAt);
        return out.toString();
    }

    private static void line(StringBuilder out, String label, String value) {
        out.append(label).append(": ")
                .append(value == null ? "-" : value).append("\n");
    }

    private static String statusRu(String status) {
        if (status == null) {
            return "-";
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

    private static String riskRu(String risk) {
        if (risk == null) {
            return "-";
        }
        switch (risk.toUpperCase(Locale.US)) {
            case "LOW":
                return "Низкий";
            case "MEDIUM":
                return "Средний";
            case "HIGH":
                return "Высокий";
            default:
                return risk;
        }
    }
}
