package ru.mirea.visitpass.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.CsvRowError;

public class CsvErrorAdapter extends ItemListAdapter<CsvRowError, CsvErrorAdapter.Holder> {

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(
                R.layout.item_csv_error, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        CsvRowError error = items.get(position);
        holder.rowText.setText(String.valueOf(error.row));
        holder.fieldText.setText(error.field == null ? "-" : error.field);
        holder.messageText.setText(
                error.message == null ? "-" : error.message);
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView rowText;
        final TextView fieldText;
        final TextView messageText;

        Holder(View itemView) {
            super(itemView);
            rowText = itemView.findViewById(R.id.csv_error_row);
            fieldText = itemView.findViewById(R.id.csv_error_field);
            messageText = itemView.findViewById(R.id.csv_error_message);
        }
    }
}
