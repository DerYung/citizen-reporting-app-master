package com.example.reportly.citizen;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.annotation.NonNull;

import com.example.reportly.R;
import com.example.reportly.databinding.FragmentCitizenReportFormCategorySelectionBinding;
import com.example.reportly.databinding.FragmentCitizenReportFormCategorySelectionItemBinding;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Arrays;
import java.util.List;

/**
 * <p>
 * A fragment that shows a list of items as a modal bottom sheet.
 * </p>
 * <p>
 * You can show this modal bottom sheet from your activity like this:
 * </p>
 * 
 * <pre>
 * CitizenReportFormCategorySelection.newInstance().show(getSupportFragmentManager(), "dialog");
 * </pre>
 */
public class CitizenReportFormCategorySelection extends BottomSheetDialogFragment {

    private FragmentCitizenReportFormCategorySelectionBinding binding;
    private String selectedCategory = null;

    // Category options
    private static final List<String> CATEGORIES = Arrays.asList(
            "Lost Item",
            "Complaint",
            "Road Incident",
            "Crime");

    public static CitizenReportFormCategorySelection newInstance() {
        return new CitizenReportFormCategorySelection();
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentCitizenReportFormCategorySelectionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Find RecyclerView by ID (not casting the root view)
        RecyclerView recyclerView = binding.categoryList;
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(new CategoryAdapter());

        // Setup Next button
        Button nextButton = binding.nextButton;
        nextButton.setOnClickListener(v -> {
            if (selectedCategory != null) {
                // Navigate to organization selection with selected category
                Intent intent = new Intent(getContext(), CitizenReportFormOrganizationSelection.class);
                intent.putExtra("selected_category", selectedCategory);
                startActivity(intent);
                dismiss();
            } else {
                Toast.makeText(getContext(), "Please select a category", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private class ViewHolder extends RecyclerView.ViewHolder {
        final TextView text;
        final View itemView;

        ViewHolder(FragmentCitizenReportFormCategorySelectionItemBinding binding) {
            super(binding.getRoot());
            text = binding.text;
            itemView = binding.getRoot();
        }
    }

    private class CategoryAdapter extends RecyclerView.Adapter<ViewHolder> {

        private int selectedPosition = -1;

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(FragmentCitizenReportFormCategorySelectionItemBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            String category = CATEGORIES.get(position);
            holder.text.setText(category);

            if (selectedPosition == position) {
                holder.itemView.setBackgroundResource(R.drawable.role_selection_background);
            } else {
                holder.itemView.setBackgroundResource(R.drawable.role_unselection_background);
            }

            // Handle selection state
            holder.itemView.setOnClickListener(v -> {
                selectedCategory = category;
                int previousSelected = selectedPosition;
                selectedPosition = holder.getAdapterPosition();

                if (previousSelected != -1) {
                    notifyItemChanged(previousSelected);
                }
                notifyItemChanged(selectedPosition);
            });
        }

        @Override
        public int getItemCount() {
            return CATEGORIES.size();
        }
    }
}