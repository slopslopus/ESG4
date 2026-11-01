package ru.mirea.visitpass.android.ui;

import android.app.Dialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.BulkRequest;
import ru.mirea.visitpass.android.model.BulkResponse;
import ru.mirea.visitpass.android.net.ApiClient;
import ru.mirea.visitpass.android.net.ErrorParser;
import ru.mirea.visitpass.android.util.Ui;

public class BulkDialog extends DialogFragment {

    private static final String ARG_IDS = "ids";
    private static final String[] OPS = {"ARCHIVE", "RESTORE", "SET_STATUS",
            "ADD_TAG", "REMOVE_TAG"};
    private static final String[] STATUS_VALUES = {"SUBMITTED", "ISSUED",
            "COMPLETED", "CANCELLED"};

    public interface Listener {
        void onBulkDone();
    }

    public static BulkDialog newInstance(ArrayList<String> ids) {
        BulkDialog dialog = new BulkDialog();
        Bundle args = new Bundle();
        args.putStringArrayList(ARG_IDS, ids);
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext())
                .inflate(R.layout.dialog_bulk, null);
        final Spinner operation = view.findViewById(R.id.bulk_operation);
        final Spinner status = view.findViewById(R.id.bulk_status);
        final EditText tag = view.findViewById(R.id.bulk_tag);
        final TextView result = view.findViewById(R.id.bulk_result);
        Button run = view.findViewById(R.id.bulk_run);
        Button close = view.findViewById(R.id.bulk_close);

        ArrayAdapter<String> opAdapter = new ArrayAdapter<>(getContext(),
                android.R.layout.simple_spinner_item, OPS);
        opAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        operation.setAdapter(opAdapter);

        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(getContext(),
                android.R.layout.simple_spinner_item, STATUS_VALUES);
        statusAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item);
        status.setAdapter(statusAdapter);

        updateVisibility(operation.getSelectedItemPosition(), status, tag);
        operation.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View v,
                            int position, long id) {
                        updateVisibility(position, status, tag);
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                });

        run.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int pos = operation.getSelectedItemPosition();
                String op = OPS[pos];
                BulkRequest body = new BulkRequest();
                Bundle args = getArguments();
                body.ids = args != null
                        ? args.getStringArrayList(ARG_IDS)
                        : new ArrayList<String>();
                body.operation = op;
                if ("SET_STATUS".equals(op)) {
                    body.status = STATUS_VALUES[status
                            .getSelectedItemPosition()];
                }
                if ("ADD_TAG".equals(op) || "REMOVE_TAG".equals(op)) {
                    body.tag = tag.getText().toString().trim();
                }
                execute(body, result);
            }
        });

        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (getActivity() instanceof Listener) {
                    ((Listener) getActivity()).onBulkDone();
                }
                dismiss();
            }
        });

        android.app.AlertDialog dialog =
                new android.app.AlertDialog.Builder(getContext())
                        .setTitle(R.string.bulk_title)
                        .setView(view)
                        .create();
        return dialog;
    }

    private static void updateVisibility(int pos, Spinner status,
            EditText tag) {
        String op = OPS[pos];
        status.setVisibility("SET_STATUS".equals(op)
                ? View.VISIBLE : View.GONE);
        tag.setVisibility("ADD_TAG".equals(op) || "REMOVE_TAG".equals(op)
                ? View.VISIBLE : View.GONE);
    }

    private void execute(BulkRequest body, final TextView result) {
        ApiClient.init(requireContext()).get().bulk(body)
                .enqueue(new Callback<BulkResponse>() {
                    @Override
                    public void onResponse(Call<BulkResponse> call,
                            Response<BulkResponse> response) {
                        if (getActivity() == null
                                || Ui.dead(getActivity())) {
                            return;
                        }
                        if (!response.isSuccessful()
                                || response.body() == null) {
                            Ui.showError(getActivity(),
                                    ErrorParser.parse(response));
                            return;
                        }
                        BulkResponse data = response.body();
                        int ok = data.succeeded != null
                                ? data.succeeded.size() : 0;
                        int fail = data.failed != null
                                ? data.failed.size() : 0;
                        StringBuilder out = new StringBuilder();
                        out.append(getString(R.string.bulk_done_fmt, ok,
                                fail));
                        if (data.failed != null) {
                            for (BulkResponse.BulkFailure f : data.failed) {
                                out.append("\n").append(f.id).append(": ")
                                        .append(f.error);
                            }
                        }
                        result.setText(out.toString());
                    }

                    @Override
                    public void onFailure(Call<BulkResponse> call,
                            Throwable t) {
                        if (getActivity() == null
                                || Ui.dead(getActivity())) {
                            return;
                        }
                        result.setText(getString(R.string.bulk_error_network));
                    }
                });
    }

    public static String formatSummary(int ok, int fail) {
        List<String> parts = new ArrayList<>();
        parts.add("ok=" + ok);
        parts.add("fail=" + fail);
        return TextUtils.join(" ", parts);
    }
}
