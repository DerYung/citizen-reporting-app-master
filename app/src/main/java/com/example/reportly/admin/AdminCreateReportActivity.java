package com.example.reportly.admin;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.adapters.AdminManageReportTemplateAdapter;
import com.example.reportly.models.FormTemplate;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth; // Import Auth
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class AdminCreateReportActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private AdminManageReportTemplateAdapter adapter;
    private List<FormTemplate> formList;
    private FirebaseFirestore db;
    private FirebaseAuth auth; // Auth instance
    private Button actionButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_create_report);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance(); // Initialize Auth

        Toolbar toolbar = findViewById(R.id.toolBar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.reportFormRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        formList = new ArrayList<>();

        adapter = new AdminManageReportTemplateAdapter(formList, form -> {
            Intent intent = new Intent(AdminCreateReportActivity.this, AdminFormBuilderActivity.class);
            intent.putExtra("FORM_DATA", form);
            intent.putExtra("FORM_ID", form.getFormId());
            startActivity(intent);
        });
        recyclerView.setAdapter(adapter);

        TabLayout tabLayout = findViewById(R.id.tabLayout);
        actionButton = findViewById(R.id.btnCreateReport);

        setupButtonCreateReport();

        // Initial fetch
        fetchReportForms();

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 0) {
                    // "MANAGE TEMPLATES" Tab
                    setupButtonCreateReport();
                    recyclerView.setVisibility(View.VISIBLE);
                    fetchReportForms();
                } else {
                    // "EDIT TEMPLATE" Tab (Placeholder)
                    setupButtonEditTemplate();
                    formList.clear();
                    adapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        TabLayout tabLayout = findViewById(R.id.tabLayout);
        if (tabLayout.getSelectedTabPosition() == 0) {
            fetchReportForms();
        }
    }

    private void fetchReportForms() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // --- FILTER: Only show forms belonging to THIS Admin (Organization ID = Admin UID) ---
        String myOrgId = auth.getCurrentUser().getUid();

        db.collection("report_forms")
                .whereEqualTo("organizationId", myOrgId) // <--- CRITICAL FILTER
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    formList.clear();
                    if (!queryDocumentSnapshots.isEmpty()) {
                        for (DocumentSnapshot document : queryDocumentSnapshots) {
                            FormTemplate form = document.toObject(FormTemplate.class);
                            if (form != null) {
                                form.setFormId(document.getId());
                                formList.add(form);
                            }
                        }
                    }
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> {
                    // Check for potential Index Error (usually rare for simple .whereEqualTo queries without sort)
                    if (e.getMessage() != null && e.getMessage().contains("index")) {
                        Log.e("AdminCreate", "Missing Index: " + e.getMessage());
                        Toast.makeText(this, "Missing Database Index! Check Logcat.", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, "Error loading forms", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setupButtonCreateReport() {
        if (actionButton == null) return;
        actionButton.setText("CREATE REPORT FORM");
        actionButton.setOnClickListener(v -> {
            Intent intent = new Intent(AdminCreateReportActivity.this, AdminFormBuilderActivity.class);
            // Note: We don't need to pass OrgID here; the Builder Activity will fetch
            // the current user's UID and save it as the organizationId.
            startActivity(intent);
        });
    }

    private void setupButtonEditTemplate() {
        if (actionButton == null) return;
        actionButton.setText("EDIT TEMPLATE");
        actionButton.setOnClickListener(v ->
                Toast.makeText(AdminCreateReportActivity.this, "Feature coming soon", Toast.LENGTH_SHORT).show()
        );
    }
}