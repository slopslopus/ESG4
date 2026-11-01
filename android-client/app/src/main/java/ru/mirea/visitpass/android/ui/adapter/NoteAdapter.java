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
import ru.mirea.visitpass.android.model.NoteResponse;

public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.Holder> {

    public interface Listener {
        void onEdit(NoteResponse item);

        void onDelete(NoteResponse item);
    }

    private final List<NoteResponse> items = new ArrayList<>();
    private final Listener listener;

    public NoteAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<NoteResponse> data) {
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
                .inflate(R.layout.item_note, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final NoteResponse item = items.get(position);
        String pin = item.pinned ? "\uD83D\uDCCC " : "";
        holder.text.setText(pin + (item.text != null ? item.text : "-"));
        String author = item.authorName != null ? item.authorName : "-";
        String time = item.createdAt != null ? item.createdAt : "-";
        holder.meta.setText(author + " · " + time);
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onEdit(item);
                }
            }
        });
        holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (listener != null) {
                    listener.onDelete(item);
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
        final TextView text;
        final TextView meta;

        Holder(View view) {
            super(view);
            text = view.findViewById(R.id.item_note_text);
            meta = view.findViewById(R.id.item_note_meta);
        }
    }
}
