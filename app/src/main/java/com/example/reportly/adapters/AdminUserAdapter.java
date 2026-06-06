package com.example.reportly.adapters;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.models.UserModel;

import java.util.List;

public class AdminUserAdapter extends RecyclerView.Adapter<AdminUserAdapter.UserViewHolder> {

    private Context context;
    private List<UserModel> userList;
    private OnUserActionClickListener listener;

    // Interface to handle button clicks inside the activity
    public interface OnUserActionClickListener {
        void onBlockClick(UserModel user, int position);
    }

    public AdminUserAdapter(Context context, List<UserModel> userList, OnUserActionClickListener listener) {
        this.context = context;
        this.userList = userList;
        this.listener = listener;
    }

    // This method is used by the Search Bar to update the list
    public void setFilteredList(List<UserModel> filteredList) {
        this.userList = filteredList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_user_row, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        UserModel user = userList.get(position);

        // 1. Set Name (Use "displayName" as per your model)
        if (user.getDisplayName() != null && !user.getDisplayName().isEmpty()) {
            holder.tvName.setText(user.getDisplayName());
        } else {
            holder.tvName.setText("No Name");
        }

        // 2. Set Email
        holder.tvEmail.setText(user.getEmail());

        // 3. Set Block Status (Visuals)
        if (user.isBlocked()) {
            holder.tvStatus.setText("BLOCKED");
            holder.tvStatus.setTextColor(Color.RED);
            holder.btnAction.setText("Unblock");
            holder.btnAction.setBackgroundColor(Color.GRAY);
        } else {
            holder.tvStatus.setText("Active");
            holder.tvStatus.setTextColor(Color.parseColor("#4CAF50")); // Green
            holder.btnAction.setText("Block");
            holder.btnAction.setBackgroundColor(Color.parseColor("#F44336")); // Red
        }

        // 4. Handle Button Click
        holder.btnAction.setOnClickListener(v -> {
            listener.onBlockClick(user, position);
        });
    }

    @Override
    public int getItemCount() {
        return userList.size();
    }

    // Holds the view elements (Text, Buttons)
    public static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvEmail, tvStatus;
        Button btnAction;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_user_name);
            tvEmail = itemView.findViewById(R.id.tv_user_email);
            tvStatus = itemView.findViewById(R.id.tv_user_status);
            btnAction = itemView.findViewById(R.id.btn_action);
        }
    }
}