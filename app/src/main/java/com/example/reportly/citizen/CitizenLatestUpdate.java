package com.example.reportly.citizen;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.reportly.R;
import com.example.reportly.adapters.StatusUpdateAdapter; // Ensure this matches your package
import com.example.reportly.models.StatusUpdate;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import java.util.ArrayList;
import java.util.List;

public class CitizenLatestUpdate extends AppCompatActivity {
    private RecyclerView recyclerView;
    private StatusUpdateAdapter adapter;
    private List<StatusUpdate> updatesList = new ArrayList<>();
    private LinearLayout noUpdatesView;
    private String reportId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_citizen_latest_update);

        reportId = getIntent().getStringExtra("REPORT_ID");

        // UI Initialization
        recyclerView = findViewById(R.id.updates_recycler_view);
        noUpdatesView = findViewById(R.id.no_updates_view);

        // Setup Toolbar back button
        Toolbar toolbar = findViewById(R.id.toolBar);
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        // Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new StatusUpdateAdapter(updatesList);
        recyclerView.setAdapter(adapter);

        if (reportId != null) {
            startListeningForUpdates();
        } else {
            noUpdatesView.setVisibility(View.VISIBLE);
        }

        // Inside onCreate
        ImageView btnRefresh = findViewById(R.id.action_refresh); //
        if (btnRefresh != null) {
            btnRefresh.setOnClickListener(v -> {
                // This triggers your SnapshotListener to fetch fresh data
                startListeningForUpdates();
                android.widget.Toast.makeText(this, "Refreshing...", android.widget.Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void startListeningForUpdates() {
        FirebaseFirestore.getInstance()
                .collection("citizen_reports").document(reportId)
                .collection("status_updates")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (value != null && !value.isEmpty()) {
                        updatesList.clear();
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            StatusUpdate update = doc.toObject(StatusUpdate.class);
                            if (update != null) updatesList.add(update);
                        }
                        adapter.notifyDataSetChanged();

                        noUpdatesView.setVisibility(View.GONE);
                        recyclerView.setVisibility(View.VISIBLE);
                    } else {
                        noUpdatesView.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    }
                });
    }
}