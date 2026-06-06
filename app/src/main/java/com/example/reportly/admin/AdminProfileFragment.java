package com.example.reportly.admin;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.reportly.MainActivity;
import com.example.reportly.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class AdminProfileFragment extends Fragment {

    private TextView tvOrgName, tvAdminEmail, tvOrgId;
    private TextView btnEditOrgInfo, btnChangePassword;
    private Button btnLogout;
    
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Initialize header views
        tvOrgName = view.findViewById(R.id.tv_org_name);
        tvAdminEmail = view.findViewById(R.id.tv_admin_email);
        tvOrgId = view.findViewById(R.id.tv_org_id);
        
        // Initialize menu items
        btnEditOrgInfo = view.findViewById(R.id.btn_edit_org_info);
        btnChangePassword = view.findViewById(R.id.btn_change_password);
        btnLogout = view.findViewById(R.id.logout_button);

        loadAdminProfile();
        setupClickListeners();
    }

    private void loadAdminProfile() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            tvAdminEmail.setText(user.getEmail());

            // Load from admins collection (based on SignIn.java pattern)
            db.collection("admins").document(user.getUid())
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            // Organization Name
                            String orgName = documentSnapshot.getString("organizationName");
                            if (orgName != null && !orgName.isEmpty()) {
                                tvOrgName.setText(orgName);
                            } else {
                                // Fallback to displayName if no org name
                                String displayName = documentSnapshot.getString("displayName");
                                if (displayName != null && !displayName.isEmpty()) {
                                    tvOrgName.setText(displayName);
                                } else {
                                    tvOrgName.setText("Organization");
                                }
                            }

                            // Organization ID
                            String orgId = documentSnapshot.getString("organizationId");
                            if (orgId != null && !orgId.isEmpty()) {
                                tvOrgId.setText("Organization ID: " + orgId);
                            } else {
                                // Use UID as fallback
                                tvOrgId.setText("Admin ID: " + user.getUid().substring(0, 8));
                            }
                        }
                    });
        }
    }

    private void setupClickListeners() {
        btnEditOrgInfo.setOnClickListener(v -> showEditOrgInfoDialog());
        btnChangePassword.setOnClickListener(v -> showChangePasswordDialog());
        btnLogout.setOnClickListener(v -> logout());
    }

    private void showEditOrgInfoDialog() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);

        final EditText orgNameInput = new EditText(getContext());
        orgNameInput.setHint("Organization Name");
        orgNameInput.setInputType(InputType.TYPE_CLASS_TEXT);
        layout.addView(orgNameInput);

        // Load current org name from admins collection
        db.collection("admins").document(user.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String orgName = doc.getString("organizationName");
                        if (orgName != null) {
                            orgNameInput.setText(orgName);
                        } else {
                            String displayName = doc.getString("displayName");
                            if (displayName != null) orgNameInput.setText(displayName);
                        }
                    }
                });

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Edit Organisation Information")
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newOrgName = orgNameInput.getText().toString().trim();
                    if (!newOrgName.isEmpty()) {
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("organizationName", newOrgName);
                        db.collection("admins").document(user.getUid())
                                .update(updates)
                                .addOnSuccessListener(aVoid -> {
                                    tvOrgName.setText(newOrgName);
                                    Toast.makeText(getContext(), "Organisation updated", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e -> 
                                    Toast.makeText(getContext(), "Failed to update", Toast.LENGTH_SHORT).show());
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showChangePasswordDialog() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null || user.getEmail() == null) return;

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);

        final EditText currentPassword = new EditText(getContext());
        currentPassword.setHint("Current Password");
        currentPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(currentPassword);

        final EditText newPassword = new EditText(getContext());
        newPassword.setHint("New Password");
        newPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(newPassword);

        final EditText confirmPassword = new EditText(getContext());
        confirmPassword.setHint("Confirm New Password");
        confirmPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        layout.addView(confirmPassword);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Change Password")
                .setView(layout)
                .setPositiveButton("Change", (dialog, which) -> {
                    String current = currentPassword.getText().toString();
                    String newPass = newPassword.getText().toString();
                    String confirm = confirmPassword.getText().toString();

                    if (current.isEmpty() || newPass.isEmpty() || confirm.isEmpty()) {
                        Toast.makeText(getContext(), "Please fill all fields", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (!newPass.equals(confirm)) {
                        Toast.makeText(getContext(), "Passwords don't match", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (newPass.length() < 8) {
                        Toast.makeText(getContext(), "Password must be at least 8 characters", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), current);
                    user.reauthenticate(credential)
                            .addOnSuccessListener(aVoid -> {
                                user.updatePassword(newPass)
                                        .addOnSuccessListener(aVoid2 -> 
                                            Toast.makeText(getContext(), "Password changed successfully", Toast.LENGTH_SHORT).show())
                                        .addOnFailureListener(e -> 
                                            Toast.makeText(getContext(), "Failed to change password", Toast.LENGTH_SHORT).show());
                            })
                            .addOnFailureListener(e -> 
                                Toast.makeText(getContext(), "Current password is incorrect", Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showDeleteAccountDialog() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Delete Admin Account")
                .setMessage("Warning: This will permanently delete your admin account. This action cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> showDeleteConfirmationDialog())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showDeleteConfirmationDialog() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null || user.getEmail() == null) return;

        final EditText passwordInput = new EditText(getContext());
        passwordInput.setHint("Enter your password to confirm");
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);
        layout.addView(passwordInput);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Confirm Deletion")
                .setView(layout)
                .setPositiveButton("Delete Forever", (dialog, which) -> {
                    String password = passwordInput.getText().toString();
                    if (password.isEmpty()) {
                        Toast.makeText(getContext(), "Please enter your password", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    AuthCredential credential = EmailAuthProvider.getCredential(user.getEmail(), password);
                    user.reauthenticate(credential)
                            .addOnSuccessListener(aVoid -> {
                                // Delete from admins collection
                                db.collection("admins").document(user.getUid())
                                        .delete()
                                        .addOnCompleteListener(task -> {
                                            user.delete()
                                                    .addOnSuccessListener(aVoid2 -> {
                                                        Toast.makeText(getContext(), "Account deleted", Toast.LENGTH_SHORT).show();
                                                        startActivity(new Intent(getActivity(), MainActivity.class));
                                                        requireActivity().finish();
                                                    })
                                                    .addOnFailureListener(e -> 
                                                        Toast.makeText(getContext(), "Failed to delete", Toast.LENGTH_SHORT).show());
                                        });
                            })
                            .addOnFailureListener(e -> 
                                Toast.makeText(getContext(), "Incorrect password", Toast.LENGTH_SHORT).show());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void logout() {
        mAuth.signOut();
        Intent intent = new Intent(getActivity(), MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}