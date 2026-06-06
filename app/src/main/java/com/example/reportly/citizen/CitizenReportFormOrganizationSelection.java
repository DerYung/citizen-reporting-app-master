package com.example.reportly.citizen;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.adapters.OrganizationAdapter;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class CitizenReportFormOrganizationSelection extends AppCompatActivity {

    private FirebaseFirestore db;
    private RecyclerView recyclerView;
    private OrganizationAdapter adapter;
    private List<OrganizationAdapter.OrganizationItem> orgList = new ArrayList<>();
    private List<String> selectedOrgIds = new ArrayList<>();
    private String selectedCategory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.item_dialog_citizen_select_organization);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Get selected category from previous screen
        selectedCategory = getIntent().getStringExtra("selected_category");

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();

        // Setup RecyclerView
        recyclerView = findViewById(R.id.organizations_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new OrganizationAdapter(orgList, currentSelection -> {
            selectedOrgIds = new ArrayList<>(currentSelection);
        });
        recyclerView.setAdapter(adapter);

        // Setup Search
        EditText searchBar = findViewById(R.id.etSearch);
        searchBar.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        // Setup Back button
        Button backButton = findViewById(R.id.back_button);
        backButton.setOnClickListener(v -> finish());

        // Setup Next button
        Button nextButton = findViewById(R.id.next_button);
        nextButton.setOnClickListener(v -> {
            if (selectedOrgIds != null && !selectedOrgIds.isEmpty()) {
                // Navigate to CitizenReportFormActivity with both category and org IDs
                Intent intent = new Intent(this, CitizenReportFormActivity.class);
                intent.putExtra("selected_category", selectedCategory);
                intent.putStringArrayListExtra("selected_org_ids", new ArrayList<>(selectedOrgIds));
                startActivity(intent);
            } else {
                Toast.makeText(this, "Please select at least one organization", Toast.LENGTH_SHORT).show();
            }
        });

        // Load organizations from Firebase
        loadOrganizations();
    }

    private void loadOrganizations() {
        db.collection("admins").get()
                .addOnSuccessListener(snapshots -> {
                    orgList.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        String uid = doc.getString("uid");
                        String name = doc.getString("organizationName");

                        // Fallbacks for display name
                        if (name == null || name.isEmpty()) {
                            name = doc.getString("displayName");
                        }
                        if (name == null || name.isEmpty()) {
                            name = "Organization";
                        }

                        if (uid != null) {
                            orgList.add(new OrganizationAdapter.OrganizationItem(name, uid));
                        }
                    }
                    adapter.filter(""); // Refresh list
                })
                .addOnFailureListener(e -> {
                    Log.e("OrgSelection", "Error loading organizations", e);
                    Toast.makeText(this, "Failed to load organizations", Toast.LENGTH_SHORT).show();
                });
    }
}