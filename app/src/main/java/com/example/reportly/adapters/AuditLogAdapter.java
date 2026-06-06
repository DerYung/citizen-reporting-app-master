package com.example.reportly.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.models.AuditLog; // Import your model

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class AuditLogAdapter extends RecyclerView.Adapter<AuditLogAdapter.ViewHolder> {

    private List<AuditLog> list;

    public AuditLogAdapter(List<AuditLog> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_audit_log, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AuditLog log = list.get(position);

        // Set Action Title
        holder.tvActionType.setText(log.getActionType());

        // Set Details
        holder.tvDetails.setText(log.getDetails());

        // Format Date (Handle null case just in case)
        String dateStr = "Unknown Date";
        if (log.getTimestamp() != null) {
            java.text.SimpleDateFormat sdf = com.example.reportly.utils.TimeZoneUtil.getMalaysiaDateFormat("MMM dd, yyyy HH:mm");
            dateStr = sdf.format(log.getTimestamp());
        }

        // Combine Email + Date
        String metaText = (log.getAdminEmail() != null ? log.getAdminEmail() : "Unknown Admin") + " • " + dateStr;
        holder.tvAdminEmail.setText(metaText);
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvActionType, tvAdminEmail, tvDetails;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvActionType = itemView.findViewById(R.id.tvActionType);
            tvAdminEmail = itemView.findViewById(R.id.tvAdminEmail);
            tvDetails = itemView.findViewById(R.id.tvDetails);
        }
    }
}