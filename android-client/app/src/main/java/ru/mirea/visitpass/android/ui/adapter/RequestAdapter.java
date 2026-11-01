package ru.mirea.visitpass.android.ui.adapter;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.mirea.visitpass.android.R;
import ru.mirea.visitpass.android.model.RequestResponse;
import ru.mirea.visitpass.android.util.UiFormat;

public class RequestAdapter
        extends RecyclerView.Adapter<RequestAdapter.Holder> {

    public interface Listener {
        void onOpen(RequestResponse item);
    }

    private final List<RequestResponse> items = new ArrayList<>();
    private final Listener listener;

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
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onOpen(item);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView code;
        final TextView visitor;
        final TextView meta;

        Holder(View view) {
            super(view);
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
