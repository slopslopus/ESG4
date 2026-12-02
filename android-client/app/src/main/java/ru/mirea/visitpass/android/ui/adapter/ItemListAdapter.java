package ru.mirea.visitpass.android.ui.adapter;

import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Base adapter holding a replaceable item list. */
public abstract class ItemListAdapter<T, H extends RecyclerView.ViewHolder>
        extends RecyclerView.Adapter<H> {

    protected final List<T> items = new ArrayList<>();

    public void setItems(List<T> data) {
        items.clear();
        if (data != null) {
            items.addAll(data);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @NonNull
    @Override
    public abstract H onCreateViewHolder(@NonNull ViewGroup parent, int viewType);
}
