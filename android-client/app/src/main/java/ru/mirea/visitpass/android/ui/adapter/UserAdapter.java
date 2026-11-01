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
import ru.mirea.visitpass.android.model.UserResponse;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.Holder> {

    public interface Listener {
        void onTap(UserResponse user);

        void onLongPress(UserResponse user);
    }

    private final List<UserResponse> items = new ArrayList<UserResponse>();
    private final Listener listener;

    public UserAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<UserResponse> users) {
        items.clear();
        if (users != null) {
            items.addAll(users);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(
                R.layout.item_user, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final UserResponse user = items.get(position);
        holder.nameText.setText(user.name == null ? "-" : user.name);
        holder.emailText.setText(user.email == null ? "-" : user.email);
        holder.stateText.setText(holder.itemView.getContext().getString(
                user.active ? R.string.users_state_active
                        : R.string.users_state_disabled));
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onTap(user);
            }
        });
        holder.itemView.setOnLongClickListener(
                new View.OnLongClickListener() {
                    @Override
                    public boolean onLongClick(View v) {
                        listener.onLongPress(user);
                        return true;
                    }
                });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView nameText;
        final TextView emailText;
        final TextView stateText;

        Holder(View itemView) {
            super(itemView);
            nameText = itemView.findViewById(R.id.user_name);
            emailText = itemView.findViewById(R.id.user_email);
            stateText = itemView.findViewById(R.id.user_state);
        }
    }
}
