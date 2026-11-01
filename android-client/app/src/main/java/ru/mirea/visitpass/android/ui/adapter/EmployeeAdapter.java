package ru.mirea.visitpass.android.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.EmployeeResponse;

public class EmployeeAdapter
        extends RecyclerView.Adapter<EmployeeAdapter.Holder> {

    public interface Listener {
        void onOpen(EmployeeResponse item);

        void onToggleActive(EmployeeResponse item);
    }

    private final List<EmployeeResponse> items = new ArrayList<>();
    private final Listener listener;

    public EmployeeAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<EmployeeResponse> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_employee, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final EmployeeResponse item = items.get(position);
        holder.name.setText(item.fullName != null ? item.fullName : "-");
        String dept = item.department != null ? item.department : "-";
        String state = holder.itemView.getContext().getString(item.active
                ? R.string.employees_state_active
                : R.string.employees_state_disabled);
        holder.meta.setText(dept + " · " + item.role + " · " + state);
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onOpen(item);
                }
            }
        });
        holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (listener != null) {
                    listener.onToggleActive(item);
                }
                return true;
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView meta;

        Holder(View view) {
            super(view);
            name = view.findViewById(R.id.item_employee_name);
            meta = view.findViewById(R.id.item_employee_meta);
        }
    }
}
