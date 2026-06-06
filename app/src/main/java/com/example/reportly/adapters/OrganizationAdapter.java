package com.example.reportly.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.reportly.R;
import java.util.ArrayList;
import java.util.List;

public class OrganizationAdapter extends RecyclerView.Adapter<OrganizationAdapter.ViewHolder> {

    public static class OrganizationItem {
        public String name;
        public String id;
        public OrganizationItem(String name, String id) { this.name = name; this.id = id; }
    }

    private List<OrganizationItem> originalList;
    private List<OrganizationItem> filteredList;

    // --- CHANGED: Store multiple selected IDs ---
    private List<String> selectedIds = new ArrayList<>();

    private OnSelectionChangedListener listener;

    // Updated Interface to return a List
    public interface OnSelectionChangedListener {
        void onSelectionChanged(List<String> currentSelection);
    }

    public OrganizationAdapter(List<OrganizationItem> list, OnSelectionChangedListener listener) {
        this.originalList = list;
        this.filteredList = new ArrayList<>(list);
        this.listener = listener;
    }

    public void filter(String text) {
        filteredList.clear();
        if (text.isEmpty()) {
            filteredList.addAll(originalList);
        } else {
            text = text.toLowerCase();
            for (OrganizationItem item : originalList) {
                if (item.name.toLowerCase().contains(text) || item.id.toLowerCase().contains(text)) {
                    filteredList.add(item);
                }
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_select_organization, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        OrganizationItem item = filteredList.get(position);

        holder.tvName.setText(item.name);
        holder.tvFullName.setText(item.id);

        // --- MULTI-SELECT CHECK ---
        boolean isSelected = selectedIds.contains(item.id);
        holder.checkBox.setChecked(isSelected);

        // Highlight background if selected
        if (isSelected) {
            holder.itemView.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#E0F2F1"))); // Light Teal
        } else {
            holder.itemView.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.parseColor("#F5F5F5")));
        }

        // Handle Click (Toggle Selection)
        holder.itemView.setOnClickListener(v -> {
            if (selectedIds.contains(item.id)) {
                selectedIds.remove(item.id); // Deselect
            } else {
                selectedIds.add(item.id);    // Select
            }
            notifyItemChanged(position); // Refresh just this row

            // Notify parent
            if (listener != null) {
                listener.onSelectionChanged(selectedIds);
            }
        });

        // Make sure clicking the checkbox icon itself works too
        holder.checkBox.setOnClickListener(v -> holder.itemView.performClick());
    }

    @Override
    public int getItemCount() { return filteredList.size(); }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvFullName;
        CheckBox checkBox;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.org_name);
            tvFullName = itemView.findViewById(R.id.org_full_name);
            checkBox = itemView.findViewById(R.id.org_checkbox);
        }
    }
}