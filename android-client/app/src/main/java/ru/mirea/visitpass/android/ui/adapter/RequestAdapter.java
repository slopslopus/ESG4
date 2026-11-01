package ru.mirea.visitpass.android.ui.adapter;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.RequestResponse;
import ru.mirea.visitpass.android.util.UiFormat;

public class RequestAdapter
        extends RecyclerView.Adapter<RequestAdapter.Holder> {

    public interface Listener {
        void onOpen(RequestResponse item);

        void onToggleSelect(RequestResponse item);
    }

    public interface SelectionListener {
        void onSelectionChanged(List<String> ids);
    }

    private final List<RequestResponse> items = new ArrayList<>();
    private final Listener listener;
    private final Set<String> selected = new HashSet<>();
    private boolean selectionMode;

    public RequestAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<RequestResponse> data) {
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
                .inflate(R.layout.item_request, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final RequestResponse item = items.get(position);
        String visitor = item.visitor != null && item.visitor.fullName != null
                ? item.visitor.fullName : "-";
        holder.code.setText(item.requestCode != null ? item.requestCode : "-");
        holder.visitor.setText(visitor);
        holder.meta.setText(UiFormat.statusRu(item.status) + " · "
                + UiFormat.dateRu(item.visitDate));
        holder.check.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
        holder.check.setOnCheckedChangeListener(null);
        holder.check.setChecked(item.id != null && selected.contains(item.id));
        holder.check.setOnCheckedChangeListener(
                (buttonView, isChecked) -> toggleId(item.id));
        holder.itemView.setOnClickListener(v -> {
            if (selectionMode) {
                toggleId(item.id);
                return;
            }
            if (listener != null) {
                listener.onOpen(item);
            }
        });
        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) {
                listener.onToggleSelect(item);
            }
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public void setSelectionMode(boolean mode) {
        selectionMode = mode;
        if (!mode) {
            selected.clear();
        }
        notifyDataSetChanged();
    }

    public boolean isSelectionMode() {
        return selectionMode;
    }

    public List<String> getSelectedIds() {
        return new ArrayList<>(selected);
    }

    public void selectId(String id) {
        if (id == null || selected.contains(id)) {
            return;
        }
        selected.add(id);
        notifyDataSetChanged();
    }

    private void toggleId(String id) {
        if (id == null) {
            return;
        }
        if (!selected.remove(id)) {
            selected.add(id);
        }
        notifyDataSetChanged();
        if (listener instanceof SelectionListener) {
            ((SelectionListener) listener).onSelectionChanged(
                    new ArrayList<>(selected));
        }
    }

    static class Holder extends RecyclerView.ViewHolder {
        final CheckBox check;
        final TextView code;
        final TextView visitor;
        final TextView meta;

        Holder(View view) {
            super(view);
            check = view.findViewById(R.id.item_request_check);
            code = view.findViewById(R.id.item_request_code);
            visitor = view.findViewById(R.id.item_request_visitor);
            meta = view.findViewById(R.id.item_request_meta);
        }
    }

    public static String tagsLine(RequestResponse item) {
        if (item.tags == null || item.tags.isEmpty()) {
            return "";
        }
        return TextUtils.join(", ", item.tags);
    }
}
