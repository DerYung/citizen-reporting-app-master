package com.example.reportly;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.annotation.NonNull;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.example.reportly.databinding.FragmentUserRoleSelectionItemBinding;
import com.example.reportly.databinding.FragmentUserRoleSelectionBinding;

import java.util.Arrays;
import java.util.List;

public class UserRoleSelection extends BottomSheetDialogFragment {

    private FragmentUserRoleSelectionBinding binding;
    private String selectedRole;

    public static UserRoleSelection newInstance() {
        return new UserRoleSelection();
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentUserRoleSelectionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding.categoryList.setLayoutManager(new LinearLayoutManager(getContext()));
        List<String> roles = Arrays.asList("CITIZEN", "ADMIN");
        ItemAdapter adapter = new ItemAdapter(roles);
        binding.categoryList.setAdapter(adapter);

        binding.nextButton.setOnClickListener(v -> {
            if (selectedRole != null) {
                Intent intent = new Intent(getActivity(), SignIn.class);
                intent.putExtra("ROLE", selectedRole);
                startActivity(intent);
                dismiss();
            } else {
                Toast.makeText(getContext(), "Please select a role", Toast.LENGTH_SHORT).show();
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

        ViewHolder(FragmentUserRoleSelectionItemBinding binding) {
            super(binding.getRoot());
            text = binding.text;
        }
    }

    private class ItemAdapter extends RecyclerView.Adapter<ViewHolder> {
        private final List<String> mRoles;
        private int selectedPosition = -1;

        ItemAdapter(List<String> roles) {
            mRoles = roles;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(FragmentUserRoleSelectionItemBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            holder.text.setText(mRoles.get(position));
            holder.itemView.setOnClickListener(v -> {
                selectedPosition = holder.getAdapterPosition();
                selectedRole = mRoles.get(selectedPosition);
                notifyDataSetChanged();
            });

            if (selectedPosition == position) {
                holder.itemView.setBackgroundResource(R.drawable.role_selection_background);
            } else {
                holder.itemView.setBackgroundResource(R.drawable.role_unselection_background);
            }
        }

        @Override
        public int getItemCount() {
            return mRoles.size();
        }
    }
}