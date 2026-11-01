package ru.mirea.visitpass.android.ui;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;


import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.NoteDto;
import ru.mirea.visitpass.android.model.NoteResponse;
import ru.mirea.visitpass.android.model.RequestResponse;
import ru.mirea.visitpass.android.model.UserDto;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ApiError;
import ru.mirea.visitpass.android.net.ErrorParser;
import ru.mirea.visitpass.android.security.SessionManager;
import ru.mirea.visitpass.android.ui.adapter.NoteAdapter;
import ru.mirea.visitpass.android.util.Ui;

public class RequestCardActivity extends SessionAwareActivity
        implements NoteAdapter.Listener {

    private String requestId;
    private RequestResponse current;
    private TextView body;
    private Button editButton;
    private Button archiveButton;
    private Button permanentButton;
    private NoteAdapter notes;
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
        permanentButton = findViewById(R.id.card_permanent);
        permanentButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmPermanent();
            }
        });
        androidx.recyclerview.widget.RecyclerView notesList =
                findViewById(R.id.card_notes);
        notesList.setLayoutManager(
                new androidx.recyclerview.widget.LinearLayoutManager(this));
        notes = new NoteAdapter(this);
        notesList.setAdapter(notes);
        findViewById(R.id.card_note_add).setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        showNoteDialog(null);
                    }
                });
        load();
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
        loadNotes();
    }

    private void load() {
        if (Ui.dead(this)) {
            return;
        }
        ApiClient.init(this).get().getRequest(requestId)
                .enqueue(new Callback<RequestResponse>() {
                    @Override
                    public void onResponse(Call<RequestResponse> call,
                            Response<RequestResponse> response) {
                        if (Ui.dead(RequestCardActivity.this)) {
                            return;
                        }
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
                        if (Ui.dead(RequestCardActivity.this)) {
                            return;
                        }
                        Ui.toast(RequestCardActivity.this,
                                getString(R.string.card_error_network));
                    }
                });
    }

    private void loadNotes() {
        if (Ui.dead(this)) {
            return;
        }
        ApiClient.init(this).get().listNotes(requestId).enqueue(
                new retrofit2.Callback<java.util.List<NoteResponse>>() {
                    @Override
                    public void onResponse(
                            retrofit2.Call<java.util.List<NoteResponse>> call,
                            Response<java.util.List<NoteResponse>> r) {
                        if (Ui.dead(RequestCardActivity.this)) {
                            return;
                        }
                        if (r.isSuccessful() && r.body() != null) {
                            notes.setItems(r.body());
                        }
                    }

                    @Override
                    public void onFailure(
                            retrofit2.Call<java.util.List<NoteResponse>> call,
                            Throwable t) {
                    }
                });
    }

    @Override
    public void onEdit(NoteResponse item) {
        if (canWrite()) {
            showNoteDialog(item);
        }
    }

    @Override
    public void onDelete(final NoteResponse item) {
        if (!canWrite()) {
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage(R.string.notes_delete_confirm)
                .setPositiveButton(android.R.string.ok,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                ApiClient.init(RequestCardActivity.this)
                                        .get().deleteNote(item.id).enqueue(
                                        new retrofit2.Callback<Void>() {
                                            @Override
                                            public void onResponse(
                                                    retrofit2.Call<Void> c,
                                                    Response<Void> r) {
                                                if (Ui.dead(
                                                        RequestCardActivity
                                                                .this)) {
                                                    return;
                                                }
                                                loadNotes();
                                            }

                                            @Override
                                            public void onFailure(
                                                    retrofit2.Call<Void> c,
                                                    Throwable t) {
                                            }
                                        });
                            }
                        })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showNoteDialog(final NoteResponse existing) {
        View view = getLayoutInflater().inflate(
                android.R.layout.simple_list_item_1, null);
        final EditText text = new EditText(this);
        final CheckBox pin = new CheckBox(this);
        pin.setText(R.string.notes_pinned);
        android.widget.LinearLayout box =
                new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.addView(text);
        box.addView(pin);
        if (existing != null) {
            text.setText(existing.text);
            pin.setChecked(existing.pinned);
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.notes_edit_title)
                .setView(box)
                .setPositiveButton(android.R.string.ok,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                String value = text.getText().toString()
                                        .trim();
                                if (value.isEmpty()) {
                                    Ui.toast(RequestCardActivity.this,
                                            getString(
                                                    R.string.notes_error_empty));
                                    return;
                                }
                                NoteDto body = new NoteDto();
                                body.text = value;
                                body.pinned = pin.isChecked();
                                retrofit2.Call<NoteResponse> call =
                                        existing == null
                                        ? ApiClient.init(
                                                RequestCardActivity.this)
                                                .get().createNote(requestId,
                                                        body)
                                        : ApiClient.init(
                                                RequestCardActivity.this)
                                                .get().updateNote(
                                                        existing.id, body);
                                call.enqueue(new retrofit2.Callback<
                                        NoteResponse>() {
                                    @Override
                                    public void onResponse(
                                            retrofit2.Call<NoteResponse> c,
                                            Response<NoteResponse> r) {
                                        if (Ui.dead(
                                                RequestCardActivity.this)) {
                                            return;
                                        }
                                        if (!r.isSuccessful()) {
                                            ApiError e =
                                                    ErrorParser.parse(r);
                                            Ui.showError(
                                                    RequestCardActivity.this,
                                                    e);
                                            return;
                                        }
                                        loadNotes();
                                    }

                                    @Override
                                    public void onFailure(
                                            retrofit2.Call<NoteResponse> c,
                                            Throwable t) {
                                        if (Ui.dead(
                                                RequestCardActivity.this)) {
                                            return;
                                        }
                                        Ui.toast(RequestCardActivity.this,
                                                getString(R.string
                                                        .notes_error_network));
                                    }
                                });
                            }
                        })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void confirmPermanent() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.card_permanent_confirm)
                .setPositiveButton(android.R.string.ok,
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                ApiClient.init(RequestCardActivity.this)
                                        .get()
                                        .deleteRequestPermanent(requestId)
                                        .enqueue(new retrofit2.Callback<
                                                java.util.Map<String,
                                                        String>>() {
                                            public void onResponse(
                                                    retrofit2.Call<
                                                            java.util.Map<
                                                                    String,
                                                                    String>>
                                                            c,
                                                    Response<java.util.Map<
                                                            String,
                                                            String>> r) {
                                                if (Ui.dead(
                                                        RequestCardActivity
                                                                .this)) {
                                                    return;
                                                }
                                                if (!r.isSuccessful()) {
                                                    Ui.showError(
                                                            RequestCardActivity
                                                                    .this,
                                                            ErrorParser
                                                                    .parse(r));
                                                    return;
                                                }
                                                finish();
                                            }

                                            @Override
                                            public void onFailure(
                                                    retrofit2.Call<
                                                            java.util.Map<
                                                                    String,
                                                                    String>>
                                                            c,
                                                    Throwable t) {
                                                if (Ui.dead(
                                                        RequestCardActivity
                                                                .this)) {
                                                    return;
                                                }
                                                Ui.toast(
                                                        RequestCardActivity
                                                                .this,
                                                        getString(R.string
                                                                .card_error_network));
                                            }
                                        });
                            }
                        })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
    private void render() {
        final RequestResponse item = current;
        if (Ui.dead(this) || current == null) {
            return;
        }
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
                permanentButton.setVisibility(
                        isAdmin() && item.archived ? View.VISIBLE : View.GONE);
                findViewById(R.id.card_note_add).setVisibility(
                        canWrite ? View.VISIBLE : View.GONE);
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
                if (Ui.dead(RequestCardActivity.this)) {
                    return;
                }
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
                if (Ui.dead(RequestCardActivity.this)) {
                    return;
                }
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
