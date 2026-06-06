package com.example.reportly.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.models.FormTemplate;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AdminManageReportTemplateAdapter extends RecyclerView.Adapter<AdminManageReportTemplateAdapter.FormViewHolder> {

    private List<FormTemplate> formList;
    private OnItemClickListener listener; // <--- 1. Define Listener

    // 2. Interface for the click event
    public interface OnItemClickListener {
        void onItemClick(FormTemplate form);
    }

    // 3. Update Constructor to accept the listener
    public AdminManageReportTemplateAdapter(List<FormTemplate> formList, OnItemClickListener listener) {
        this.formList = formList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FormViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_report_form_card, parent, false);
        return new FormViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FormViewHolder holder, int position) {
        FormTemplate form = formList.get(position);

        holder.tvTitle.setText(form.getFormTitle());

        if (form.getCreatedAt() > 0) {
            SimpleDateFormat sdf = new SimpleDateFormat("EEE, MMM dd • h:mm a", Locale.getDefault());
            holder.tvDate.setText(sdf.format(new Date(form.getCreatedAt())));
        } else {
            holder.tvDate.setText("Date unavailable");
        }

        int sectionCount = (form.getSections() != null) ? form.getSections().size() : 0;
        holder.tvOwner.setText(sectionCount + " Sections");

        // 4. Set the Click Listener on the ItemView (the whole card)
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(form);
            }
        });
    }

    @Override
    public int getItemCount() {
        return formList.size();
    }

    public static class FormViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDate, tvOwner;
        ImageView ivImage, ivOwnerIcon;

        public FormViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.form_title);
            tvDate = itemView.findViewById(R.id.form_date_time);
            tvOwner = itemView.findViewById(R.id.form_owner);
            ivImage = itemView.findViewById(R.id.report_image);
            ivOwnerIcon = itemView.findViewById(R.id.owner_icon);
        }
    }
}