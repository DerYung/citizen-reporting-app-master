package com.example.reportly.citizen;

import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.adapters.OrganizationAdapter;
import com.example.reportly.adapters.ReportFormsAdapter;
import com.example.reportly.models.FormTemplate;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class CitizenReportFormActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ReportFormsAdapter adapter;
    private List<FormTemplate> formList;
    private FirebaseFirestore db;
    private TextView tvEmptyState;
    private Button actionButton;

    // Store selected IDs
    private List<String> tempSelectedOrgIds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_citizen_report_form);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Toolbar toolbar = findViewById(R.id.toolBar);
        toolbar.setNavigationOnClickListener(v -> finish());

        db = FirebaseFirestore.getInstance();
        recyclerView = findViewById(R.id.reportFormRecyclerView);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        actionButton = findViewById(R.id.actionButton);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        formList = new ArrayList<>();

        adapter = new ReportFormsAdapter(formList, form -> {
            Intent intent = new Intent(CitizenReportFormActivity.this, CitizenReportFillActivity.class);
            intent.putExtra("selected_form", form);
            startActivity(intent);
        });

        recyclerView.setAdapter(adapter);

        // Open Dialog
        actionButton.setOnClickListener(v -> showOrganizationSearchDialog());

        toggleEmptyState(true);
    }

    private void showOrganizationSearchDialog() {
        // 1. Safe Context Check
        if (isFinishing() || isDestroyed()) return;

        Dialog dialog = new Dialog(this, android.R.style.Theme_Translucent_NoTitleBar);
        dialog.setContentView(R.layout.item_dialog_citizen_select_organization);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        }

        // 2. Bind Views with Null Checks
        EditText searchBar = dialog.findViewById(R.id.etSearch);
        RecyclerView orgRecyclerView = dialog.findViewById(R.id.organizations_recycler_view);
        View btnBack = dialog.findViewById(R.id.back_button); // Use View generic to avoid casting errors
        View btnNext = dialog.findViewById(R.id.next_button);

        if (orgRecyclerView == null) {
            Toast.makeText(this, "Error: Dialog Layout ID mismatch", Toast.LENGTH_SHORT).show();
            return;
        }

        // 3. Setup RecyclerView
        orgRecyclerView.setLayoutManager(new LinearLayoutManager(this)); // Use 'this' Activity context
        List<OrganizationAdapter.OrganizationItem> orgList = new ArrayList<>();

        OrganizationAdapter orgAdapter = new OrganizationAdapter(orgList, currentSelection -> {
            tempSelectedOrgIds = new ArrayList<>(currentSelection);
        });
        orgRecyclerView.setAdapter(orgAdapter);

        // 4. Fetch Data SAFELY
        db.collection("admins").get()
                .addOnSuccessListener(snapshots -> {
                    // Check if Activity is still alive before updating UI
                    if (isFinishing() || isDestroyed()) return;

                    orgList.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        String uid = doc.getString("uid");
                        String name = doc.getString("organizationName");

                        // Fallbacks for display name
                        if (name == null || name.isEmpty()) name = doc.getString("displayName");
                        if (name == null || name.isEmpty()) name = "Organization"; // Generic fallback

                        if (uid != null) {
                            orgList.add(new OrganizationAdapter.OrganizationItem(name, uid));
                        }
                    }
                    orgAdapter.filter(""); // Refresh list
                })
                .addOnFailureListener(e -> {
                    Log.e("OrgDialog", "Error loading organizations", e);
                    Toast.makeText(this, "Failed to load organizations", Toast.LENGTH_SHORT).show();
                });

        // 5. Setup Listeners
        if (searchBar != null) {
            searchBar.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    orgAdapter.filter(s.toString());
                }
                @Override public void afterTextChanged(Editable s) {}
            });
        }

        if (btnBack != null) {
            btnBack.setOnClickListener(v -> dialog.dismiss());
        }

        if (btnNext != null) {
            btnNext.setOnClickListener(v -> {
                if (tempSelectedOrgIds != null && !tempSelectedOrgIds.isEmpty()) {
                    fetchFormTemplates(tempSelectedOrgIds);
                    dialog.dismiss();
                } else {
                    Toast.makeText(this, "Please select at least one organization", Toast.LENGTH_SHORT).show();
                }
            });
        }

        dialog.show();
    }

    private void fetchFormTemplates(List<String> organizationIds) {
        if (organizationIds.isEmpty()) return;

        if (organizationIds.size() > 10) {
            Toast.makeText(this, "Limit: Select up to 10 organizations.", Toast.LENGTH_LONG).show();
            return;
        }

        db.collection("report_forms")
                .whereIn("organizationId", organizationIds)
                .get()
                .addOnCompleteListener(task -> {
                    if (isFinishing() || isDestroyed()) return; // Safety check

                    if (task.isSuccessful()) {
                        formList.clear();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            try {
                                FormTemplate form = document.toObject(FormTemplate.class);
                                form.setFormId(document.getId());
                                formList.add(form);
                            } catch (Exception e) {
                                Log.e("FirestoreError", "Error parsing form", e);
                            }
                        }
                        adapter.notifyDataSetChanged();
                        toggleEmptyState(formList.isEmpty());

                        if(formList.isEmpty()){
                            Toast.makeText(this, "No forms found.", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.e("FetchError", "Error getting forms", task.getException());
                        Toast.makeText(this, "Error loading forms.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void toggleEmptyState(boolean isEmpty) {
        if (isEmpty) {
            tvEmptyState.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            tvEmptyState.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }
}