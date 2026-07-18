package com.example.revolut;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

/**
 * Adapter for displaying users in RecyclerView
 */
public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {

    private List<User> users;
    private OnUserClickListener listener;

    public interface OnUserClickListener {
        void onUserClick(User user);
    }

    public UserAdapter(List<User> users, OnUserClickListener listener) {
        this.users = users;
        this.listener = listener;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        User user = users.get(position);
        holder.bind(user, listener);
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        private TextView tvUsername;
        private TextView tvEmail;
        private TextView tvRole;
        private TextView tvStatus;
        private TextView tvVerified;
        private com.google.android.material.button.MaterialButton btnGoToIt;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            tvUsername = itemView.findViewById(R.id.tv_user_username);
            tvEmail = itemView.findViewById(R.id.tv_user_email);
            tvRole = itemView.findViewById(R.id.tv_user_role);
            tvStatus = itemView.findViewById(R.id.tv_user_status);
            tvVerified = itemView.findViewById(R.id.tv_user_verified);
            btnGoToIt = itemView.findViewById(R.id.btn_go_to_it);
        }

        public void bind(User user, OnUserClickListener listener) {
            tvUsername.setText(user.getUsername());
            tvEmail.setText(user.getEmail());
            tvRole.setText("Role: " + user.getRole());
            tvStatus.setText("Status: " + user.getStatus());
            tvVerified.setText("Verified: " + (user.isVerified() ? "✓" : "✗"));

            itemView.setOnClickListener(v -> listener.onUserClick(user));
            if (btnGoToIt != null) {
                btnGoToIt.setOnClickListener(v -> listener.onUserClick(user));
            }
        }
    }
}

