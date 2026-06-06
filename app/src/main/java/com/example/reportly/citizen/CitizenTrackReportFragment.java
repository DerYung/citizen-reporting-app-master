package com.example.reportly.citizen;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.adapters.CitizenTrackReportAdapter;
import com.example.reportly.models.CitizenReport;
import com.example.reportly.utils.FuzzySearch;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class CitizenTrackReportFragment extends Fragment {

    private RecyclerView recyclerView;
    private TabLayout tabLayout;
    private CitizenTrackReportAdapter adapter;
    private ImageView actionMore;

    private List<CitizenReport> allReportsList;
    private List<CitizenReport> displayList;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    // Search and filter params
    private String searchQuery = "";
    private String statusFilter = "all";
    private boolean showLost = true, showRoad = true, showCorruption = true, showComplaint = true;
    private boolean sortNewestFirst = true;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_citizen_track_report, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 1. Initialize Firebase
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        // 2. Setup Recycler View
        recyclerView = view.findViewById(R.id.reports_recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        allReportsList = new ArrayList<>();
        displayList = new ArrayList<>();

        adapter = new CitizenTrackReportAdapter(displayList);
        recyclerView.setAdapter(adapter);

        // 3. Setup Tabs
        tabLayout = view.findViewById(R.id.tabLayout);
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                filterReports(tab.getPosition());
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        // 4. Setup Overflow Menu
        actionMore = view.findViewById(R.id.action_more);
        if (actionMore != null) {
            actionMore.setOnClickListener(v -> showOverflowMenu(v));
        }

        // 5. Load Data
        fetchUserReports();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Check for search/filter params from Dashboard
        loadSearchFilterParams();
    }

    private void loadSearchFilterParams() {
        if (getActivity() instanceof CitizenHostActivity) {
            Bundle params = ((CitizenHostActivity) getActivity()).getSearchFilterParams();
            if (params != null) {
                searchQuery = params.getString("SEARCH_QUERY", "");
                statusFilter = params.getString("STATUS_FILTER", "all");
                showLost = params.getBoolean("SHOW_LOST", true);
                showRoad = params.getBoolean("SHOW_ROAD", true);
                showCorruption = params.getBoolean("SHOW_CORRUPTION", true);
                showComplaint = params.getBoolean("SHOW_COMPLAINT", true);

                // Refresh with new filters
                filterReports(tabLayout.getSelectedTabPosition());
            }
        }
    }

    private void fetchUserReports() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(getContext(), "Please sign in.", Toast.LENGTH_SHORT).show();
            return;
        }

        String currentUserId = auth.getCurrentUser().getUid();

        db.collection("citizen_reports")
                .whereEqualTo("userId", currentUserId)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        Log.e("CitizenTrack", "Listen failed.", e);
                        return;
                    }

                    if (snapshots != null) {
                        allReportsList.clear();
                        for (DocumentSnapshot doc : snapshots) {
                            try {
                                CitizenReport report = doc.toObject(CitizenReport.class);
                                if (report != null) {
                                    report.setReportId(doc.getId());
                                    allReportsList.add(report);
                                }
                            } catch (Exception ex) {
                                Log.e("CitizenTrack", "Error parsing report", ex);
                            }
                        }

                        // Sort by timestamp (Newest First)
                        Collections.sort(allReportsList, (r1, r2) ->
                                Long.compare(r2.getTimestamp(), r1.getTimestamp())
                        );

                        // Check for any pending search params
                        loadSearchFilterParams();

                        // Refresh the UI
                        filterReports(tabLayout.getSelectedTabPosition());
                    }
                });
    }

    private void filterReports(int tabIndex) {
        displayList.clear();

        for (CitizenReport report : allReportsList) {
            String status = report.getStatus();
            if (status == null) status = "Pending";

            // 1. Apply tab filter (Pending/Past)
            boolean matchesTab = false;
            if (tabIndex == 0) {
                // TAB 0: Active (Pending, In Process, Forwarded)
                matchesTab = status.equalsIgnoreCase("Pending") ||
                        status.equalsIgnoreCase("In Process") ||
                        status.equalsIgnoreCase("Forwarded");
            } else {
                // TAB 1: Past (Resolved, Rejected)
                matchesTab = status.equalsIgnoreCase("Resolved") ||
                        status.equalsIgnoreCase("Rejected");
            }
            if (!matchesTab) continue;

            // 2. Apply status filter from bottom sheet
            if (!"all".equals(statusFilter)) {
                if ("pending".equals(statusFilter)) {
                    if (!status.equalsIgnoreCase("Pending") &&
                            !status.equalsIgnoreCase("In Process") &&
                            !status.equalsIgnoreCase("Forwarded")) {
                        continue;
                    }
                } else if ("resolved".equals(statusFilter)) {
                    if (!status.equalsIgnoreCase("Resolved") &&
                            !status.equalsIgnoreCase("Rejected")) {
                        continue;
                    }
                }
            }

            // 3. Apply category filter
            String title = report.getReportTitle();
            if (title != null) {
                String lowerTitle = title.toLowerCase();
                boolean matchesCategory = false;
                if (lowerTitle.contains("lost") && showLost) matchesCategory = true;
                else if (lowerTitle.contains("road") && showRoad) matchesCategory = true;
                else if (lowerTitle.contains("corruption") && showCorruption) matchesCategory = true;
                else if (lowerTitle.contains("complaint") && showComplaint) matchesCategory = true;
                else if (!lowerTitle.contains("lost") && !lowerTitle.contains("road") &&
                        !lowerTitle.contains("corruption") && !lowerTitle.contains("complaint")) {
                    // Other categories - show if any filter is enabled
                    matchesCategory = showLost || showRoad || showCorruption || showComplaint;
                }
                if (!matchesCategory) continue;
            }

            // 4. Apply fuzzy search filter
            if (searchQuery != null && !searchQuery.isEmpty()) {
                boolean matchesSearch = false;

                // Search by report ID (exact or contains match)
                String reportId = report.getReportId();
                if (reportId != null && (reportId.equalsIgnoreCase(searchQuery) ||
                        reportId.toLowerCase().contains(searchQuery.toLowerCase()))) {
                    matchesSearch = true;
                }

                // Search in title
                if (!matchesSearch && FuzzySearch.fuzzyMatch(searchQuery, report.getReportTitle())) {
                    matchesSearch = true;
                }

                // Search in status
                if (!matchesSearch && FuzzySearch.fuzzyMatch(searchQuery, status)) {
                    matchesSearch = true;
                }

                // Search in answers (location, description)
                if (!matchesSearch && report.getAnswers() != null) {
                    Map<String, Object> answers = report.getAnswers();
                    
                    // Check location
                    Object location = answers.get("location");
                    if (location != null && FuzzySearch.fuzzyMatch(searchQuery, location.toString())) {
                        matchesSearch = true;
                    }
                    
                    // Check description
                    if (!matchesSearch) {
                        Object description = answers.get("description");
                        if (description != null && FuzzySearch.fuzzyMatch(searchQuery, description.toString())) {
                            matchesSearch = true;
                        }
                    }

                    // Search in all answer values as fallback
                    if (!matchesSearch) {
                        for (Object value : answers.values()) {
                            if (value != null && FuzzySearch.fuzzyMatch(searchQuery, value.toString())) {
                                matchesSearch = true;
                                break;
                            }
                        }
                    }
                }

                if (!matchesSearch) continue;
            }

            displayList.add(report);
        }

        adapter.notifyDataSetChanged();

        // Show message if no results
        if (displayList.isEmpty() && searchQuery != null && !searchQuery.isEmpty()) {
            Toast.makeText(getContext(), "No reports found for: " + searchQuery, Toast.LENGTH_SHORT).show();
        }
    }

    private void showOverflowMenu(View anchor) {
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.getMenuInflater().inflate(R.menu.citizen_track_report_menu, popup.getMenu());

        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_filter) {
                showFilterBottomSheet();
                return true;
            } else if (id == R.id.action_refresh) {
                fetchUserReports();
                Toast.makeText(getContext(), "Refreshing...", Toast.LENGTH_SHORT).show();
                return true;
            } else if (id == R.id.action_sort_newest) {
                sortNewestFirst = true;
                sortReports();
                Toast.makeText(getContext(), "Sorted by Newest", Toast.LENGTH_SHORT).show();
                return true;
            } else if (id == R.id.action_sort_oldest) {
                sortNewestFirst = false;
                sortReports();
                Toast.makeText(getContext(), "Sorted by Oldest", Toast.LENGTH_SHORT).show();
                return true;
            }
            return false;
        });

        popup.show();
    }

    private void sortReports() {
        if (sortNewestFirst) {
            Collections.sort(allReportsList, (r1, r2) ->
                    Long.compare(r2.getTimestamp(), r1.getTimestamp()));
        } else {
            Collections.sort(allReportsList, (r1, r2) ->
                    Long.compare(r1.getTimestamp(), r2.getTimestamp()));
        }
        filterReports(tabLayout.getSelectedTabPosition());
    }

    private void showFilterBottomSheet() {
        if (getContext() == null) return;

        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(requireContext());
        View sheetView = getLayoutInflater().inflate(R.layout.citizen_filter_bottom_sheet, null);
        bottomSheetDialog.setContentView(sheetView);

        // Bind category filter views
        CheckBox cbLost = sheetView.findViewById(R.id.cb_lost_item);
        CheckBox cbRoad = sheetView.findViewById(R.id.cb_road);
        CheckBox cbCorruption = sheetView.findViewById(R.id.cb_corruption);
        CheckBox cbComplaint = sheetView.findViewById(R.id.cb_complaint);
        Button btnApply = sheetView.findViewById(R.id.btn_apply_filters);

        // Set current state
        cbLost.setChecked(showLost);
        cbRoad.setChecked(showRoad);
        cbCorruption.setChecked(showCorruption);
        cbComplaint.setChecked(showComplaint);

        btnApply.setOnClickListener(v -> {
            // Save category selection
            showLost = cbLost.isChecked();
            showRoad = cbRoad.isChecked();
            showCorruption = cbCorruption.isChecked();
            showComplaint = cbComplaint.isChecked();

            // Apply filters
            filterReports(tabLayout.getSelectedTabPosition());

            bottomSheetDialog.dismiss();
            Toast.makeText(getContext(), "Filters Applied", Toast.LENGTH_SHORT).show();
        });

        bottomSheetDialog.show();
    }
}