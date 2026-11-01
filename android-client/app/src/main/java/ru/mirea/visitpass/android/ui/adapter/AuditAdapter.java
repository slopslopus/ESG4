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
import ru.mirea.visitpass.android.model.AuditEventDto;

public class AuditAdapter extends RecyclerView.Adapter<AuditAdapter.Holder> {

    private final List<AuditEventDto> items =
            new ArrayList<AuditEventDto>();

    public void setItems(List<AuditEventDto> events) {
        items.clear();
        if (events != null) {
            items.addAll(events);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(
                R.layout.item_audit, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        AuditEventDto event = items.get(position);
        holder.createdText.setText(orDash(event.createdAt));
        holder.typeText.setText(orDash(event.eventType));
        holder.entityText.setText(
                orDash(event.entityType) + " / " + orDash(event.entityUuid));
        holder.descText.setText(orDash(event.description));
        holder.corrText.setText(orDash(event.correlationId));
        holder.userText.setText(orDash(event.username));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    private static String orDash(String value) {
        return value == null || value.isEmpty() ? "-" : value;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView createdText;
        final TextView typeText;
        final TextView entityText;
        final TextView descText;
        final TextView corrText;
        final TextView userText;

        Holder(View itemView) {
            super(itemView);
            createdText = itemView.findViewById(R.id.audit_created);
            typeText = itemView.findViewById(R.id.audit_type);
            entityText = itemView.findViewById(R.id.audit_entity);
            descText = itemView.findViewById(R.id.audit_desc);
            corrText = itemView.findViewById(R.id.audit_corr);
            userText = itemView.findViewById(R.id.audit_user);
        }
    }
}
