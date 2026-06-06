package com.example.reportly.adapters;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.admin.AdminReportDetailsActivity;
import com.example.reportly.models.CitizenReport;

import java.util.Date;
import java.util.List;


public class AdminManageReportsSubmittedAdapter extends RecyclerView.Adapter<AdminManageReportsSubmittedAdapter.ViewHolder> {

    private List<CitizenReport> reportList;

    public AdminManageReportsSubmittedAdapter(List<CitizenReport> reportList) {
        this.reportList = reportList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Uses your specific item layout
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_manage_report_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CitizenReport report = reportList.get(position);

        // 1. Report ID
        String shortId = (report.getReportId() != null && report.getReportId().length() > 8)
                ? report.getReportId().substring(0, 8)
                : report.getReportId();
        holder.tvId.setText("ID: " + shortId);

        // 2. Report Title
        holder.tvReportType.setText(report.getReportTitle() != null ? report.getReportTitle() : "General Report");

        // 3. Location
        if (report.getAnswers() != null && report.getAnswers().containsKey("Location")) {
            holder.tvLocation.setText(report.getAnswers().get("Location").toString());
        } else {
            holder.tvLocation.setText("Location N/A");
        }

        // 4. Date
        if (report.getTimestamp() > 0) {
            String dateString = DateFormat.format("EEE, MMM dd • h:mm a", new Date(report.getTimestamp())).toString();
            holder.tvDateTime.setText(dateString);
        }

        // 5. Status
        String status = report.getStatus();
        holder.tvStatus.setText(status);
        setStatusColor(holder.tvStatus, status);

        // --- CLICK LISTENER ---
        holder.itemView.setOnClickListener(v -> {
            Context context = v.getContext();
            Intent intent = new Intent(context, AdminReportDetailsActivity.class);
            intent.putExtra("REPORT_DATA", report);
            context.startActivity(intent);
        });
    }

    private void setStatusColor(TextView tv, String status) {
        if ("Pending".equalsIgnoreCase(status)) {
            tv.setBackgroundColor(Color.parseColor("#FF9800")); // Orange
        } else if ("Resolved".equalsIgnoreCase(status)) {
            tv.setBackgroundColor(Color.parseColor("#4CAF50")); // Green
        } else if ("Rejected".equalsIgnoreCase(status)) {
            tv.setBackgroundColor(Color.parseColor("#F44336")); // Red
        } else if ("In Process".equalsIgnoreCase(status)) {
            tv.setBackgroundColor(Color.parseColor("#03A9F4")); // Blue
        } else if ("Forwarded".equalsIgnoreCase(status)) {
            tv.setBackgroundColor(Color.parseColor("#9C27B0")); // Purple
        } else {
            tv.setBackgroundColor(Color.GRAY);
        }
    }

    @Override
    public int getItemCount() {
        return reportList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDateTime, tvStatus, tvId, tvReportType, tvLocation;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDateTime = itemView.findViewById(R.id.form_date_time);
            tvStatus = itemView.findViewById(R.id.report_status);
            tvId = itemView.findViewById(R.id.form_title);
            tvReportType = itemView.findViewById(R.id.report_type_text);
            tvLocation = itemView.findViewById(R.id.form_owner);
        }
    }
    // Add this inside your AdminManageReportsSubmittedAdapter class
    public void setFilteredList(List<CitizenReport> filteredList) {
        this.reportList = filteredList;
        notifyDataSetChanged();
    }
}