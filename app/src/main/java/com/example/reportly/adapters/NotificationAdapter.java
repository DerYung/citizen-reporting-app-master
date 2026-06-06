package com.example.reportly.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.reportly.R;
import com.example.reportly.models.NotificationItem;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {

    private List<NotificationItem> list;
    private boolean isAdminMode;

    // Constructor for Citizen (default)
    public NotificationAdapter(List<NotificationItem> list) {
        this.list = list;
        this.isAdminMode = false;
    }

    // Constructor with mode flag
    public NotificationAdapter(List<NotificationItem> list, boolean isAdminMode) {
        this.list = list;
        this.isAdminMode = isAdminMode;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        NotificationItem item = list.get(position);
        holder.title.setText(item.getTitle());
        holder.message.setText(item.getMessage());

        // 1. Time Format
        long timeInMillis = item.getTimestamp();
        holder.date.setText(timeInMillis > 0 ?
                android.text.format.DateUtils.getRelativeTimeSpanString(timeInMillis, System.currentTimeMillis(),
                        android.text.format.DateUtils.MINUTE_IN_MILLIS, android.text.format.DateUtils.FORMAT_ABBREV_RELATIVE)
                : "Just now");

        // 2. Combined Styling & Dot Logic
        if (!item.isRead()) {
            holder.title.setTypeface(null, android.graphics.Typeface.BOLD);
            if (holder.unreadDot != null) holder.unreadDot.setVisibility(View.VISIBLE);
        } else {
            holder.title.setTypeface(null, android.graphics.Typeface.NORMAL);
            if (holder.unreadDot != null) holder.unreadDot.setVisibility(View.GONE);
        }

        // 3. Click to mark as read
        holder.itemView.setOnClickListener(v -> {
            if (!item.isRead()) {
                String notifId = item.getNotificationId();
                if (notifId == null || notifId.isEmpty()) {
                    android.util.Log.e("NotifAdapter", "Missing notifId");
                    return;
                }

                // Use different Firestore path based on mode
                if (isAdminMode) {
                    // Admin: admin_notifications/{docId}
                    FirebaseFirestore.getInstance()
                            .collection("admin_notifications")
                            .document(notifId)
                            .update("isRead", true)
                            .addOnSuccessListener(aVoid -> {
                                item.setRead(true);
                                notifyItemChanged(position);
                            })
                            .addOnFailureListener(e -> 
                                android.util.Log.e("NotifAdapter", "Failed: " + e.getMessage()));
                } else {
                    // Citizen: citizen_notifications/{userId}/my_alerts/{docId}
                    String userId = FirebaseAuth.getInstance().getUid();
                    if (userId == null) return;

                    FirebaseFirestore.getInstance()
                            .collection("citizen_notifications")
                            .document(userId)
                            .collection("my_alerts")
                            .document(notifId)
                            .update("isRead", true)
                            .addOnSuccessListener(aVoid -> {
                                item.setRead(true);
                                notifyItemChanged(position);
                            })
                            .addOnFailureListener(e -> 
                                android.util.Log.e("NotifAdapter", "Failed: " + e.getMessage()));
                }
            }
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView title, message, date;
        View unreadDot;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.notifTitle);
            message = itemView.findViewById(R.id.notifMessage);
            date = itemView.findViewById(R.id.notifDate);
            unreadDot = itemView.findViewById(R.id.unreadDot);
        }
    }
}
