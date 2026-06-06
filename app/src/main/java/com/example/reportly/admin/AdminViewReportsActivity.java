package com.example.reportly.admin;

import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.adapters.AdminManageReportsSubmittedAdapter;
import com.example.reportly.models.CitizenReport;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class AdminViewReportsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private AdminManageReportsSubmittedAdapter adapter;
    private List<CitizenReport> reportList;
    private List<CitizenReport> fullReportList;
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    // NEW: Listener variable to manage the connection
    private ListenerRegistration reportListener;
    private String reportType = "all";
    private String pendingSearchQuery = null; // Add this line
    private SearchView searchView; // Promote this to a class variable

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_view_reports);


        //get the filter passed from dashboard
        if (getIntent().hasExtra("REPORT_TYPE")) {
            reportType = getIntent().getStringExtra("REPORT_TYPE");
        }

        android.widget.ImageView btnBack = findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> {
            finish(); // This closes the activity and returns to the previous screen
        });
        // 2. Setup Lists
        reportList = new ArrayList<>();
        fullReportList = new ArrayList<>(); // FIX: You missed this line!

        // Setup RecyclerView
        recyclerView = findViewById(R.id.reports_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdminManageReportsSubmittedAdapter(reportList);
        recyclerView.setAdapter(adapter);

        // 4. Setup Search View
        searchView = findViewById(R.id.searchView); // Assign to the CLASS variable
        android.widget.TextView headerTitle = findViewById(R.id.header_title);

        searchView.setOnSearchClickListener(new android.view.View.OnClickListener() {
            @Override
            public void onClick(android.view.View v) {
                headerTitle.setVisibility(android.view.View.GONE); // Hide title when search opens
            }
        });

        searchView.setOnCloseListener(new SearchView.OnCloseListener() {
            @Override
            public boolean onClose() {
                headerTitle.setVisibility(android.view.View.VISIBLE); // Show title when search closes
                return false;
            }
        });

        // Optional: Make text white to be visible on blue header
        try {
            EditText searchEditText = searchView.findViewById(androidx.appcompat.R.id.search_src_text);
            searchEditText.setTextColor(getResources().getColor(android.R.color.white));
            searchEditText.setHintTextColor(getResources().getColor(android.R.color.white));
        } catch (Exception e) {
            e.printStackTrace();
        }

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterReports(newText);
                return true;
            }
        });

        String incomingSearch = getIntent().getStringExtra("SEARCH_QUERY");
        if (incomingSearch != null && !incomingSearch.isEmpty()) {
            // 1. Save the query for later
            pendingSearchQuery = incomingSearch;

            // 2. Set the visual text in the bar
            if (searchView != null) {
                searchView.setQuery(incomingSearch, false);
                searchView.setIconified(false); // Make sure it's expanded
            }
        }

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
    }
    // 6. Filter Logic
    // 6. Filter Logic (Updated for ID, Status, and Title)
    // 6. Filter Logic (Upgraded to check 'answers' map for Status)
    private void filterReports(String text) {
        List<CitizenReport> filteredList = new ArrayList<>();

        if (text == null || text.isEmpty()) {
            filteredList.addAll(fullReportList); // Restore full list
        } else {
            String searchText = text.toLowerCase().trim();

            for (CitizenReport item : fullReportList) {
                // 1. Get ID
                String id = item.getReportId() != null ? item.getReportId().toLowerCase() : "";

                // 2. Get Title (Check field AND answers map)
                String title = "";
                if (item.getReportTitle() != null) {
                    title = item.getReportTitle().toLowerCase();
                } else if (item.getAnswers() != null && item.getAnswers().containsKey("reportTitle")) {
                    title = String.valueOf(item.getAnswers().get("reportTitle")).toLowerCase();
                }

                // 3. Get Status (Check field AND answers map) - THIS IS THE FIX
                String status = "";
                if (item.getStatus() != null) {
                    status = item.getStatus().toLowerCase();
                } else if (item.getAnswers() != null && item.getAnswers().containsKey("status")) {
                    status = String.valueOf(item.getAnswers().get("status")).toLowerCase();
                }

                // 4. Check Match
                if (id.contains(searchText) || status.contains(searchText) || title.contains(searchText)) {
                    filteredList.add(item);
                }
            }
        }

        // Update the adapter
        if (filteredList.isEmpty() && !fullReportList.isEmpty()) {
            // Optional: Toast.makeText(this, "No Report Found", Toast.LENGTH_SHORT).show();
        }
        adapter.setFilteredList(filteredList);
    }

    // NEW: Start listening when the activity becomes visible
    @Override
    protected void onStart() {
        super.onStart();
        startListeningForReports();
    }

    // NEW: Stop listening when the activity goes to background (saves battery/data)
    @Override
    protected void onStop() {
        super.onStop();
        if (reportListener != null) {
            reportListener.remove();
            reportListener = null;
        }
    }

    private void startListeningForReports() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Session expired.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String myAdminUid = auth.getCurrentUser().getUid();

        Query query = db.collection("citizen_reports")
                .orderBy("timestamp", Query.Direction.DESCENDING);

        if ("recent".equals(reportType)) {
            query = query.limit(20);
        }

        // 5. Attach the Listener
        reportListener = query.addSnapshotListener((value, error) -> {
            if (error != null) {
                Log.e("AdminReports", "Listen failed.", error);
                return;
            }

            if (value != null) {
                Log.d("AdminReports", "Found " + value.size() + " documents");

                reportList.clear();
                fullReportList.clear();
                for (DocumentSnapshot doc : value) {
                    try {
                        CitizenReport report = doc.toObject(CitizenReport.class);
                        if (report != null) {
                            report.setReportId(doc.getId());
                            reportList.add(report);
                            fullReportList.add(report);
                        }
                    } catch (Exception e) {
                        Log.e("AdminReports", "Error parsing report", e);
                    }
                }
                if (pendingSearchQuery != null) {
                    filterReports(pendingSearchQuery);
                    pendingSearchQuery = null; // Clear it so we don't get stuck
                } else {
                    // Otherwise, show everything
                    adapter.notifyDataSetChanged();
                }
            }else {
                Log.d("AdminReports", "Value is null");
            }
        });
    }
}