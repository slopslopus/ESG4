package ru.mirea.visitpass.android.ui;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.io.IOException;
import java.io.InputStream;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.ImportApply;
import ru.mirea.visitpass.android.model.ImportPreview;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ApiError;
import ru.mirea.visitpass.android.net.ErrorParser;
import ru.mirea.visitpass.android.net.VisitPassApi;
import ru.mirea.visitpass.android.ui.adapter.CsvErrorAdapter;
import ru.mirea.visitpass.android.util.CsvFiles;
import ru.mirea.visitpass.android.util.Ui;

public class CsvActivity extends SessionAwareActivity {

    private static final int PICK_IMPORT = 101;
    private static final int CREATE_EXPORT = 102;
    private static final MediaType CSV_TYPE =
            MediaType.parse("text/csv");

    private VisitPassApi api;
    private TextView statusText;
    private TextView previewText;
    private TextView resultText;
    private RecyclerView errorsView;
    private CsvErrorAdapter errorsAdapter;
    private Button applyCreateButton;
    private Button applyUpsertButton;

    private byte[] pendingBytes;
    private String pendingName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_csv);
        api = ApiClient.init(this).get();

        statusText = findViewById(R.id.csv_status);
        previewText = findViewById(R.id.csv_preview);
        resultText = findViewById(R.id.csv_result);
        errorsView = findViewById(R.id.csv_errors);
        applyCreateButton = findViewById(R.id.csv_apply_create);
        applyUpsertButton = findViewById(R.id.csv_apply_upsert);

        errorsAdapter = new CsvErrorAdapter();
        errorsView.setLayoutManager(new LinearLayoutManager(this));
        errorsView.setAdapter(errorsAdapter);
        setApplyEnabled(false);

        findViewById(R.id.csv_import_button).setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(
                                Intent.ACTION_OPEN_DOCUMENT);
                        intent.addCategory(Intent.CATEGORY_OPENABLE);
                        intent.setType("*/*");
                        startActivityForResult(intent, PICK_IMPORT);
                    }
                });
        applyCreateButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyImport("CREATE_ONLY");
            }
        });
        applyUpsertButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyImport("UPSERT");
            }
        });
        findViewById(R.id.csv_export_button).setOnClickListener(
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent intent = new Intent(
                                Intent.ACTION_CREATE_DOCUMENT);
                        intent.addCategory(Intent.CATEGORY_OPENABLE);
                        intent.setType("text/csv");
                        intent.putExtra(Intent.EXTRA_TITLE,
                                "requests.csv");
                        startActivityForResult(intent, CREATE_EXPORT);
                    }
                });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode,
            @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null
                || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        if (requestCode == PICK_IMPORT) {
            onImportPicked(uri);
        } else if (requestCode == CREATE_EXPORT) {
            onExportTarget(uri);
        }
    }

    private void onImportPicked(Uri uri) {
        byte[] bytes;
        try {
            bytes = CsvFiles.readBytes(getContentResolver(), uri);
        } catch (IOException e) {
            setStatus(getString(R.string.csv_read_error));
            return;
        }
        if (bytes.length == 0) {
            setStatus(getString(R.string.csv_empty_error));
            setApplyEnabled(false);
            return;
        }
        pendingBytes = bytes;
        pendingName = CsvFiles.displayName(getContentResolver(), uri);
        setStatus(getString(R.string.csv_preview_loading));
        api.importPreview(part(pendingBytes, pendingName)).enqueue(
                new Callback<ImportPreview>() {
                    @Override
                    public void onResponse(Call<ImportPreview> call,
                            Response<ImportPreview> response) {
                        if (Ui.dead(CsvActivity.this)) {
                            return;
                        }
                        if (!response.isSuccessful()
                                || response.body() == null) {
                            ApiError error = ErrorParser.parse(response);
                            Ui.showError(CsvActivity.this, error);
                            setApplyEnabled(false);
                            return;
                        }
                        renderPreview(response.body());
                    }

                    @Override
                    public void onFailure(Call<ImportPreview> call,
                            Throwable t) {
                        if (Ui.dead(CsvActivity.this)) {
                            return;
                        }
                        Ui.toast(CsvActivity.this,
                                getString(R.string.csv_network_error));
                        setApplyEnabled(false);
                    }
                });
    }

    private void renderPreview(final ImportPreview preview) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                previewText.setText(getString(
                        R.string.csv_valid_count, preview.validCount));
                resultText.setText("");
                if (preview.errors != null) {
                    errorsAdapter.setItems(preview.errors);
                }
                if (preview.errors == null
                        || preview.errors.isEmpty()) {
                    setStatus(getString(R.string.csv_preview_ok));
                    setApplyEnabled(true);
                } else {
                    setStatus(getString(R.string.csv_preview_errors,
                            preview.errors.size()));
                    setApplyEnabled(false);
                }
            }
        });
    }

    private void applyImport(String mode) {
        if (pendingBytes == null) {
            return;
        }
        setApplyEnabled(false);
        setStatus(getString(R.string.csv_apply_loading));
        api.importApply(part(pendingBytes, pendingName), mode).enqueue(
                new Callback<ImportApply>() {
                    @Override
                    public void onResponse(Call<ImportApply> call,
                            Response<ImportApply> response) {
                        if (Ui.dead(CsvActivity.this)) {
                            return;
                        }
                        if (!response.isSuccessful()
                                || response.body() == null) {
                            ApiError error = ErrorParser.parse(response);
                            Ui.showError(CsvActivity.this, error);
                            return;
                        }
                        renderApply(response.body());
                    }

                    @Override
                    public void onFailure(Call<ImportApply> call,
                            Throwable t) {
                        if (Ui.dead(CsvActivity.this)) {
                            return;
                        }
                        Ui.toast(CsvActivity.this,
                                getString(R.string.csv_network_error));
                    }
                });
    }

    private void renderApply(final ImportApply result) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                resultText.setText(getString(R.string.csv_apply_result,
                        result.created, result.updated,
                        result.errors == null
                                ? 0 : result.errors.size()));
                if (result.errors != null) {
                    errorsAdapter.setItems(result.errors);
                }
                setStatus(getString(R.string.csv_apply_done));
            }
        });
    }

    private void onExportTarget(final Uri uri) {
        setStatus(getString(R.string.csv_export_loading));
        Intent src = getIntent();
        String q = strOrNull(src, RequestListActivity.EXTRA_FILTER_Q);
        String status = strOrNull(src,
                RequestListActivity.EXTRA_FILTER_STATUS);
        Boolean escort = null;
        if (src.hasExtra(RequestListActivity.EXTRA_FILTER_ESCORT)) {
            escort = src.getBooleanExtra(
                    RequestListActivity.EXTRA_FILTER_ESCORT, false);
        }
        String risk = strOrNull(src,
                RequestListActivity.EXTRA_FILTER_RISK);
        String tag = strOrNull(src,
                RequestListActivity.EXTRA_FILTER_TAG);
        String archived = strOrNull(src,
                RequestListActivity.EXTRA_FILTER_ARCHIVED);
        if (archived == null) {
            archived = "active";
        }
        Integer min = intOrNull(src,
                RequestListActivity.EXTRA_FILTER_MIN);
        Integer max = intOrNull(src,
                RequestListActivity.EXTRA_FILTER_MAX);
        api.exportRequests(q, null, status, escort, risk, tag, archived,
                min, max).enqueue(new Callback<ResponseBody>() {
                    @Override
                    public void onResponse(Call<ResponseBody> call,
                            Response<ResponseBody> response) {
                        if (Ui.dead(CsvActivity.this)) {
                            return;
                        }
                        if (!response.isSuccessful()
                                || response.body() == null) {
                            ApiError error = ErrorParser.parse(response);
                            Ui.showError(CsvActivity.this, error);
                            return;
                        }
                        final InputStream in =
                                response.body().byteStream();
                        // Streaming body must be consumed off the main
                        // thread: socket reads there throw
                        // NetworkOnMainThreadException and truncate output.
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    CsvFiles.writeBytes(
                                            getContentResolver(), uri, in);
                                } catch (IOException e) {
                                    if (!Ui.dead(CsvActivity.this)) {
                                        setStatus(getString(R.string
                                                .csv_write_error));
                                    }
                                    return;
                                }
                                if (!Ui.dead(CsvActivity.this)) {
                                    setStatus(getString(R.string
                                            .csv_export_done));
                                }
                            }
                        }).start();
                    }

                    @Override
                    public void onFailure(Call<ResponseBody> call,
                            Throwable t) {
                        if (Ui.dead(CsvActivity.this)) {
                            return;
                        }
                        Ui.toast(CsvActivity.this,
                                getString(R.string.csv_network_error));
                    }
                });
    }

    private static String strOrNull(Intent src, String key) {
        String v = src.getStringExtra(key);
        return v == null || v.isEmpty() ? null : v;
    }

    private static Integer intOrNull(Intent src, String key) {
        return src.hasExtra(key)
                ? Integer.valueOf(src.getIntExtra(key, 0)) : null;
    }

    private static MultipartBody.Part part(byte[] bytes, String name) {
        RequestBody body = RequestBody.create(CSV_TYPE, bytes);
        return MultipartBody.Part.createFormData("file", name, body);
    }

    private void setApplyEnabled(final boolean enabled) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                applyCreateButton.setEnabled(enabled);
                applyUpsertButton.setEnabled(enabled);
            }
        });
    }

    private void setStatus(final String text) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                statusText.setText(text);
            }
        });
    }
}
