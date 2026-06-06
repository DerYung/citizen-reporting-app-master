package com.example.reportly.citizen;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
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
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class CitizenProfileFragment extends Fragment {

    private TextView tvProfileName;
    private TextView btnEditPersonalInfo, btnChangePassword;
    private MaterialSwitch switchNotifications;
    private Button btnLogout;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private SharedPreferences sharedPreferences;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_citizen_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        sharedPreferences = requireActivity().getSharedPreferences("ReportLYPrefs", Context.MODE_PRIVATE);

        // Initialize views
        tvProfileName = view.findViewById(R.id.profile_name);
        btnEditPersonalInfo = view.findViewById(R.id.edit_personal_info_button);
        btnChangePassword = view.findViewById(R.id.btn_change_password);
        switchNotifications = view.findViewById(R.id.switch_notifications);
        btnLogout = view.findViewById(R.id.logout_button);

        loadUserProfile();
        loadNotificationPreference();
        setupClickListeners();
    }

    private void loadUserProfile() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            // Load from citizens collection (based on SignIn.java pattern)
            db.collection("citizens").document(user.getUid())
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String displayName = documentSnapshot.getString("displayName");
                            if (displayName != null && !displayName.isEmpty()) {
                                tvProfileName.setText(displayName.toUpperCase());
                            } else if (user.getEmail() != null) {
                                tvProfileName.setText(user.getEmail());
                            }
                        }
                    });
        }
    }

    private void loadNotificationPreference() {
        boolean isEnabled = sharedPreferences.getBoolean("notifications_enabled", true);
        switchNotifications.setChecked(isEnabled);
    }

    private void setupClickListeners() {
        // Notification switch
        switchNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("notifications_enabled", isChecked).apply();
        });

        // Edit Personal Info
        btnEditPersonalInfo.setOnClickListener(v -> showEditPersonalInfoDialog());

        // Change Password
        btnChangePassword.setOnClickListener(v -> showChangePasswordDialog());

        // Logout
        btnLogout.setOnClickListener(v -> logout());
    }

    private void showEditPersonalInfoDialog() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);

        final EditText nameInput = new EditText(getContext());
        nameInput.setHint("Full Name");
        nameInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        layout.addView(nameInput);

        // Load current name from citizens collection
        db.collection("citizens").document(user.getUid())
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        String name = doc.getString("displayName");
                        if (name != null) nameInput.setText(name);
                    }
                });

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Edit Personal Information")
                .setView(layout)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newName = nameInput.getText().toString().trim();
                    if (!newName.isEmpty()) {
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("displayName", newName);
                        db.collection("citizens").document(user.getUid())
                                .update(updates)
                                .addOnSuccessListener(aVoid -> {
                                    tvProfileName.setText(newName.toUpperCase());
                                    Toast.makeText(getContext(), "Profile updated", Toast.LENGTH_SHORT).show();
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
                .setTitle("Delete Account")
                .setMessage("Are you sure you want to delete your account? This action cannot be undone.")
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
                                // Delete from citizens collection
                                db.collection("citizens").document(user.getUid())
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