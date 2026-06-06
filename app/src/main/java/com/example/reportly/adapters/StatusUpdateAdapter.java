package com.example.reportly.adapters; // Ensure this matches your folder structure

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.models.StatusUpdate; // Ensure this points to your Model class

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
public class StatusUpdateAdapter extends RecyclerView.Adapter<StatusUpdateAdapter.ViewHolder> {
    private List<StatusUpdate> updates;

    public StatusUpdateAdapter(List<StatusUpdate> updates) { this.updates = updates; }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_citizen_latest_update, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        StatusUpdate update = updates.get(position);
        holder.tvMessage.setText(update.getMessage());

        // Use Malaysia timezone
        java.text.SimpleDateFormat sdf = com.example.reportly.utils.TimeZoneUtil.getMalaysiaDateFormat("dd MMM yyyy - h:mm a");
        holder.tvTime.setText(sdf.format(new Date(update.getTimestamp())).toUpperCase());
    }

    @Override
    public int getItemCount() { return updates.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvMessage, tvTime;
        public ViewHolder(View itemView) {
            super(itemView);
            // Swap these to match your design
            tvMessage = itemView.findViewById(R.id.update_message);
            tvTime = itemView.findViewById(R.id.update_date);
        }
    }
}
