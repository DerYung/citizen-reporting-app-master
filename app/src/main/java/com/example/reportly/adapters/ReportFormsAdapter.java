package com.example.reportly.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.models.FormTemplate;

import java.util.List;

public class ReportFormsAdapter extends RecyclerView.Adapter<ReportFormsAdapter.ReportFormViewHolder> {

    private final List<FormTemplate> reportForms;
    private final OnFormClickListener listener;

    public interface OnFormClickListener {
        void onFormClick(FormTemplate form);
    }

    public ReportFormsAdapter(List<FormTemplate> reportForms, OnFormClickListener listener) {
        this.reportForms = reportForms;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ReportFormViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_report_form_card, parent, false);
        return new ReportFormViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReportFormViewHolder holder, int position) {
        FormTemplate currentForm = reportForms.get(position);
        holder.bind(currentForm, listener);
    }

    @Override
    public int getItemCount() {
        return reportForms != null ? reportForms.size() : 0;
    }

    static class ReportFormViewHolder extends RecyclerView.ViewHolder {

        private final TextView tvTitle, tvOwner, tvDateTime;
        private final ImageView imgReport;

        public ReportFormViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.form_title);
            tvOwner = itemView.findViewById(R.id.form_owner);
            tvDateTime = itemView.findViewById(R.id.form_date_time);
            imgReport = itemView.findViewById(R.id.report_image);
        }

        public void bind(FormTemplate form, OnFormClickListener listener) {
            tvTitle.setText(form.getFormTitle());

            // --- FIX IS HERE: Use getOrganizationName() instead of getOwner() ---
            if (form.getOrganizationName() != null) {
                tvOwner.setText(form.getOrganizationName());
            } else {
                // Fallback in case old data exists
                tvOwner.setText("ReportLy Official");
            }

            tvDateTime.setText(form.getFormattedDate());

            itemView.setOnClickListener(v -> listener.onFormClick(form));
        }
    }
}