package com.example.reportly.admin;

import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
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
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.models.CitizenReport;
import com.example.reportly.utils.AuditManager;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminManageReportBottomSheet extends BottomSheetDialogFragment {

    private CitizenReport report;
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    // UI Elements
    private Button btnVerify, btnForward, btnResolve, btnReject;
    private Button btnApply, btnReset;
    private EditText etComment;

    // Search Elements
    private LinearLayout layoutOrgSearch;
    private EditText etSearchOrg;
    private RecyclerView rvOrgSuggestions;

    // Logic State
    private String selectedStatus = null;
    private boolean isForwardingMode = false;
    private String selectedOrgId = null;

    // Data
    private List<OrganizationItem> allOrgs = new ArrayList<>();
    private OrgAdapter orgAdapter;

    // Helper Class
    private static class OrganizationItem {
        String name;
        String id;
        public OrganizationItem(String name, String id) {
            this.name = name;
            this.id = id;
        }
    }

    public static AdminManageReportBottomSheet newInstance(CitizenReport report) {
        AdminManageReportBottomSheet fragment = new AdminManageReportBottomSheet();
        Bundle args = new Bundle();
        args.putSerializable("report_data", report);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            report = (CitizenReport) getArguments().getSerializable("report_data");
        }
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.admin_manage_report_bottom_sheet, container, false);

        btnVerify = view.findViewById(R.id.btnVerify);
        btnForward = view.findViewById(R.id.btnForward);
        btnResolve = view.findViewById(R.id.btnResolve);
        btnReject = view.findViewById(R.id.btnReject);
        btnApply = view.findViewById(R.id.btnApply);
        btnReset = view.findViewById(R.id.btnReset);
        etComment = view.findViewById(R.id.etComment);

        layoutOrgSearch = view.findViewById(R.id.layoutOrgSearch);
        etSearchOrg = view.findViewById(R.id.etSearchOrg);
        rvOrgSuggestions = view.findViewById(R.id.rvOrgSuggestions);

        rvOrgSuggestions.setLayoutManager(new LinearLayoutManager(getContext()));
        orgAdapter = new OrgAdapter(new ArrayList<>(), this::onOrganizationSelected);
        rvOrgSuggestions.setAdapter(orgAdapter);

        fetchOrganizationsFromDB();
        setupSearchListener();

        btnVerify.setOnClickListener(v -> selectAction(btnVerify, "In Process", false));
        btnResolve.setOnClickListener(v -> selectAction(btnResolve, "Resolved", false));
        btnReject.setOnClickListener(v -> selectAction(btnReject, "Rejected", false));
        btnForward.setOnClickListener(v -> selectAction(btnForward, null, true));

        btnApply.setOnClickListener(v -> applyChanges());
        btnReset.setOnClickListener(v -> dismiss());

        return view;
    }

    private void setupSearchListener() {
        etSearchOrg.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { filterList(s.toString()); }
            @Override
            public void afterTextChanged(Editable s) {}
        });
        etSearchOrg.setOnClickListener(v -> {
            if (etSearchOrg.getText().toString().isEmpty()) filterList("");
        });
    }

    private void filterList(String query) {
        if (!isForwardingMode) return;
        List<OrganizationItem> filtered = new ArrayList<>();
        for (OrganizationItem item : allOrgs) {
            if (item.name.toLowerCase().contains(query.toLowerCase())) {
                filtered.add(item);
            }
        }
        orgAdapter.updateList(filtered);
        rvOrgSuggestions.setVisibility(filtered.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void onOrganizationSelected(OrganizationItem item) {
        selectedOrgId = item.id;
        etSearchOrg.setText(item.name);
        etSearchOrg.setSelection(item.name.length());
        rvOrgSuggestions.setVisibility(View.GONE);
    }

    private void selectAction(Button selectedBtn, String status, boolean isForwarding) {
        resetButtonStyle(btnVerify);
        resetButtonStyle(btnForward);
        resetButtonStyle(btnResolve);
        resetButtonStyle(btnReject);

        selectedBtn.setBackgroundTintList(ContextCompat.getColorStateList(getContext(), R.color.teal));
        selectedBtn.setTextColor(Color.WHITE);

        this.selectedStatus = status;
        this.isForwardingMode = isForwarding;

        if (isForwarding) {
            layoutOrgSearch.setVisibility(View.VISIBLE);
            etSearchOrg.setText("");
            selectedOrgId = null;
            rvOrgSuggestions.setVisibility(View.GONE);
        } else {
            layoutOrgSearch.setVisibility(View.GONE);
            selectedOrgId = null;
        }
    }

    private void resetButtonStyle(Button btn) {
        btn.setBackgroundTintList(ContextCompat.getColorStateList(getContext(), R.color.white));
        btn.setTextColor(Color.parseColor("#9E9E9E"));
    }

    private void fetchOrganizationsFromDB() {
        if (auth.getCurrentUser() == null) return;
        String currentId = auth.getCurrentUser().getUid();

        db.collection("admins").get()
                .addOnSuccessListener(snapshots -> {
                    allOrgs.clear();
                    for (DocumentSnapshot doc : snapshots) {
                        String uid = doc.getString("uid");
                        String targetId = (uid != null) ? uid : doc.getId();

                        if (!targetId.equals(currentId)) {
                            String name = doc.getString("displayName");
                            if (name == null || name.isEmpty()) name = doc.getString("email");
                            if (name != null) allOrgs.add(new OrganizationItem(name, targetId));
                        }
                    }
                });
    }

    // ==========================================
    //  UPDATED APPLY LOGIC FOR UPDATE HISTORY
    // ==========================================

    private void applyChanges() {
        if (report == null) return;

        Map<String, Object> updates = new HashMap<>();
        String comment = etComment.getText().toString().trim();

        // 1. Prepare the History Entry Object
        Map<String, Object> historyEntry = new HashMap<>();
        historyEntry.put("timestamp", System.currentTimeMillis());
        historyEntry.put("comment", comment); // Save comment in history

        // 2. Determine Action Type
        if (isForwardingMode) {
            if (selectedOrgId == null) {
                etSearchOrg.setError("Please select an organization");
                return;
            }

            // Updates for Forwarding
            updates.put("organizationId", selectedOrgId);
            updates.put("status", "Forwarded");
            updates.put("adminComment", comment); // Update root comment

            // Set history status
            historyEntry.put("status", "Forwarded");

            // Add to history array
            updates.put("updateHistory", FieldValue.arrayUnion(historyEntry));

            updateReportAndNotify(updates, "Forwarded");

        } else if (selectedStatus != null) {
            // Updates for Status Change
            updates.put("status", selectedStatus);
            updates.put("adminComment", comment); // Update root comment

            // Set history status
            historyEntry.put("status", selectedStatus);

            // Add to history array
            updates.put("updateHistory", FieldValue.arrayUnion(historyEntry));

            updateReportAndNotify(updates, selectedStatus);
        } else {
            Toast.makeText(getContext(), "Please select an action", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateReportAndNotify(Map<String, Object> updates, String actionType) {
        db.collection("citizen_reports").document(report.getReportId())
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    // --- NEW AUDIT LOG CODE STARTS HERE ---
                    String logDetails = "Status changed to " + actionType;
                    String comment = etComment.getText().toString().trim();
                    if(!comment.isEmpty()){
                        logDetails += ". Note: " + comment;
                    }

                    // Log the action to the 'audit_logs' collection
                    AuditManager.logAction(
                            "UPDATE_STATUS",
                            report.getReportId(),
                            logDetails
                    );
                    // --- NEW AUDIT LOG CODE ENDS HERE ---

                    pushSystemUpdate(report.getReportId(), report.getUserId(), actionType);

                    // Determine message based on action
                    String msg = "Your report is now " + actionType;

                    // Also create the separate notification document
                    createNotification(msg);

                    Toast.makeText(getContext(), "Update Successful", Toast.LENGTH_SHORT).show();
                    dismiss();
                    if (getActivity() != null) {
                        if (isForwardingMode) getActivity().finish();
                        else getActivity().recreate();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void createNotification(String messageBody) {
        if (report.getUserId() == null || report.getUserId().isEmpty()) {
            Log.e("AdminBottom", "Cannot send notification: UserId missing");
            return;
        }

        Map<String, Object> notification = new HashMap<>();
        notification.put("title", "Report Update");
        notification.put("message", messageBody);
        notification.put("read", false);
        notification.put("reportId", report.getReportId());
        notification.put("timestamp", System.currentTimeMillis());
        notification.put("userId", report.getUserId());

        db.collection("notifications").add(notification);
    }

    // Adapter Class
    private static class OrgAdapter extends RecyclerView.Adapter<OrgAdapter.ViewHolder> {
        private List<OrganizationItem> list;
        private final OnItemClickListener listener;

        interface OnItemClickListener { void onItemClick(OrganizationItem item); }

        public OrgAdapter(List<OrganizationItem> list, OnItemClickListener listener) {
            this.list = list;
            this.listener = listener;
        }

        public void updateList(List<OrganizationItem> newList) {
            this.list = newList;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_1, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            OrganizationItem item = list.get(position);
            holder.text.setText(item.name);
            holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
        }

        @Override
        public int getItemCount() { return list.size(); }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView text;
            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                text = itemView.findViewById(android.R.id.text1);
            }
        }
    }
    private void pushSystemUpdate(String reportId, String citizenId, String newStatus) {
        long now = System.currentTimeMillis();

        // 1. Log the History (Timeline) for the "Latest Update" screen
        Map<String, Object> log = new HashMap<>();
        log.put("message", "Status changed to: " + newStatus);
        log.put("timestamp", now);
        db.collection("citizen_reports").document(reportId)
                .collection("status_updates").add(log);

        // 2. Log the Alert (Notification Bell) matching NotificationItem variables
        Map<String, Object> alert = new HashMap<>();
        alert.put("title", "Report Updated");
        alert.put("message", "Your report for " + reportId + " is now " + newStatus);
        alert.put("timestamp", now); // long type
        alert.put("isRead", false);   // boolean type
        alert.put("reportId", reportId); // String type

        db.collection("citizen_notifications").document(citizenId)
                .collection("my_alerts").add(alert);
    }
}