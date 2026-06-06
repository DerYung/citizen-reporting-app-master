package com.example.reportly.citizen;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;

import com.example.reportly.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import android.widget.ArrayAdapter;

public class CitizenDashboardFragment extends Fragment {

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private View notificationBadge;
    private TextView tvReportTitle, tvReportLocation, tvDateDay, tvDateMonth;
    private View btnMakeReport, cardRecentReport;
    private View emptyStateView;

    private View btnLatestUpdate;
    private View btnSubmitFeedback;
    private View notificationBtn;
    private View menuButton;
    private AutoCompleteTextView searchBar;
    private Button filterButton;

    private String latestReportId;

    // Filter states
    private String statusFilter = "all"; // "all", "pending", "resolved"
    private boolean showLost = true, showRoad = true, showCorruption = true, showComplaint = true;
    
    // Listener registration for cleanup
    private ListenerRegistration notificationListener;


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_citizen_dashboard, container, false);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        notificationBadge = view.findViewById(R.id.notification_badge);
        notificationBtn = view.findViewById(R.id.notification_button);
        btnSubmitFeedback = view.findViewById(R.id.button3);
        btnLatestUpdate = view.findViewById(R.id.button2);
        menuButton = view.findViewById(R.id.menu_button);

        // Initialize UI
        tvReportTitle = view.findViewById(R.id.tvRecentReportTitle);
        tvReportLocation = view.findViewById(R.id.tvRecentReportLocation);
        tvDateDay = view.findViewById(R.id.tvRecentDay);
        tvDateMonth = view.findViewById(R.id.tvRecentMonth);
        btnMakeReport = view.findViewById(R.id.btnMakeReport);
        cardRecentReport = view.findViewById(R.id.cardRecentReport);
        emptyStateView = view.findViewById(R.id.emptyStateView);
        View seeAll = view.findViewById(R.id.textView5);
        searchBar = view.findViewById(R.id.search_bar);
        filterButton = view.findViewById(R.id.filter_button);

        // Setup search bar - navigate to Track Reports with search query
        if (searchBar != null) {
            searchBar.setOnEditorActionListener((v, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                    String query = searchBar.getText().toString().trim();
                    if (!query.isEmpty()) {
                        // Check if it's a suggestion format "ID | Title [Status]" and extract ID
                        if (query.contains(" | ")) {
                            query = query.split(" \\| ")[0].trim();
                        }
                        navigateToTrackReportsWithSearch(query);
                    }
                    return true;
                }
                return false;
            });

            // Setup autocomplete suggestions
            setupSearchSuggestions();

            // Handle when user clicks a suggestion
            searchBar.setOnItemClickListener((parent, view1, position, id) -> {
                String selectedText = (String) parent.getItemAtPosition(position);
                // Extract the ID from "ID | Title [Status]" format
                if (selectedText.contains(" | ")) {
                    String extractedId = selectedText.split(" \\| ")[0].trim();
                    navigateToTrackReportsWithSearch(extractedId);
                } else {
                    navigateToTrackReportsWithSearch(selectedText);
                }
            });
        }

        // Setup filter button
        if (filterButton != null) {
            filterButton.setOnClickListener(v -> showFilterBottomSheet());
        }

        // Setup menu button to open drawer
        if (menuButton != null) {
            menuButton.setOnClickListener(v -> {
                if (getActivity() instanceof CitizenHostActivity) {
                    ((CitizenHostActivity) getActivity()).openDrawer();
                }
            });
        }

        // Setup "Make a Report" button link
        if (btnMakeReport != null) {
            btnMakeReport.setOnClickListener(v -> {
                // Change 'CitizenReportFormActivity' to your actual Form List activity name
                Intent intent = new Intent(getActivity(), CitizenReportFormActivity.class);
                startActivity(intent);
            });
        }

        if (btnLatestUpdate != null) {
            btnLatestUpdate.setOnClickListener(v -> {
                if (auth.getCurrentUser() == null) return;

                db.collection("citizen_reports")
                        .whereEqualTo("userId", auth.getCurrentUser().getUid())
                        .orderBy("timestamp", Query.Direction.DESCENDING) // This requires an index!
                        .limit(1)
                        .get()
                        .addOnSuccessListener(queryDocumentSnapshots -> {
                            if (!queryDocumentSnapshots.isEmpty()) {
                                String latestId = queryDocumentSnapshots.getDocuments().get(0).getId();
                                Intent intent = new Intent(getActivity(), CitizenLatestUpdate.class);
                                intent.putExtra("REPORT_ID", latestId);
                                startActivity(intent);
                            } else {
                                android.widget.Toast.makeText(getContext(), "No reports found.", android.widget.Toast.LENGTH_SHORT).show();
                            }
                        })
                        .addOnFailureListener(e -> {
                            // This will tell you if you need to create a Firestore Index
                            Log.e("Dashboard", "Query failed: " + e.getMessage());
                            android.widget.Toast.makeText(getContext(), "Error: Please check Logcat", android.widget.Toast.LENGTH_LONG).show();
                        });
            });
        }

        if (notificationBtn != null) {
            notificationBtn.setOnClickListener(v -> {
                // 1. Immediately clear the badge locally for instant feedback
                notificationBadge.setVisibility(View.GONE);


                // 3. Open the inbox
                Intent intent = new Intent(getActivity(), CitizenNotificationActivity.class);
                startActivity(intent);
            });
        }

        if (seeAll != null) {
            seeAll.setOnClickListener(v -> {
                // Option A: If "Track Reports" is a different Fragment in a BottomNav
                if (getActivity() != null) {
                    com.google.android.material.bottomnavigation.BottomNavigationView bottomNav =
                            getActivity().findViewById(R.id.bottom_navigation_view); // Change to your actual Nav ID
                    if (bottomNav != null) {
                        // This triggers the switch to your 'Report' tab
                        bottomNav.setSelectedItemId(R.id.nav_report); // Change to your actual menu ID for reports
                    }
                }
            });
        }

        if (cardRecentReport != null) {
            cardRecentReport.setOnClickListener(v -> {
                if (latestReportId != null) {
                    Intent intent = new Intent(getActivity(), CitizenLatestUpdate.class);
                    intent.putExtra("REPORT_ID", latestReportId);
                    startActivity(intent);
                }
            });
        }


        // 2. Setup the Badge Listener
        setupNotificationListener();

        loadLatestUserReport();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // This forces the dashboard to check Firestore for the 'feedbackSubmitted' flag again
        loadLatestUserReport();
    }

    private void loadLatestUserReport() {
        if (auth.getCurrentUser() == null) return;
        String currentUserId = auth.getCurrentUser().getUid();

        db.collection("citizen_reports")
                .whereEqualTo("userId", currentUserId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        DocumentSnapshot doc = queryDocumentSnapshots.getDocuments().get(0);
                        latestReportId = doc.getId();
                        String status = doc.getString("status");

                        // Check the newly integrated lock field
                        Boolean isSubmitted = doc.getBoolean("feedbackSubmitted");

                        updateUI(doc);
                        cardRecentReport.setVisibility(View.VISIBLE);

                        if (btnSubmitFeedback != null) {
                            // Only show if resolved/rejected AND feedback is NOT yet submitted
                            if (("Resolved".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status))
                                    && (isSubmitted == null || !isSubmitted)) {

                                btnSubmitFeedback.setVisibility(View.VISIBLE);
                                btnSubmitFeedback.setOnClickListener(v -> {
                                    Intent intent = new Intent(getActivity(), CitizenFeedback.class);
                                    intent.putExtra("REPORT_ID", latestReportId);
                                    startActivity(intent);
                                });
                            } else {
                                btnSubmitFeedback.setVisibility(View.GONE);
                            }
                        }
                        // Hide empty state when we have reports
                        if (emptyStateView != null) emptyStateView.setVisibility(View.GONE);
                    } else {
                        cardRecentReport.setVisibility(View.GONE);
                        if (btnSubmitFeedback != null) btnSubmitFeedback.setVisibility(View.GONE);
                        // Show empty state when no reports
                        if (emptyStateView != null) emptyStateView.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> Log.e("Dashboard", "Error fetching report", e));
    }

    private void updateUI(DocumentSnapshot doc) {
        String title = doc.getString("reportTitle");
        // Status can be used if location is not saved in the document
        String location = doc.getString("location");
        if (location == null) location = doc.getString("status");

        Long timestamp = doc.getLong("timestamp");

        tvReportTitle.setText(title);
        tvReportLocation.setText(location);

        if (timestamp != null) {
            Date date = new Date(timestamp);
            // Format for the day (04) and Month (NOV) using Malaysia timezone
            tvDateDay.setText(com.example.reportly.utils.TimeZoneUtil.getMalaysiaDateFormat("dd").format(date));
            tvDateMonth.setText(com.example.reportly.utils.TimeZoneUtil.getMalaysiaDateFormat("MMM").format(date).toUpperCase());
        }
    }
    private void setupNotificationListener() {
        if (auth.getCurrentUser() == null) return;
        String userId = auth.getCurrentUser().getUid();

        // Listen specifically for UNREAD alerts sent by the Admin
        notificationListener = db.collection("citizen_notifications")
                .document(userId)
                .collection("my_alerts")
                .whereEqualTo("isRead", false)
                .addSnapshotListener((value, error) -> {
                    // Check if fragment is still attached before updating UI
                    if (!isAdded()) return;
                    
                    if (value != null) {
                        // Show badge if there is at least one unread message
                        if (value.size() > 0) {
                            notificationBadge.setVisibility(View.VISIBLE);
                        } else {
                            notificationBadge.setVisibility(View.GONE);
                        }
                    }
                });
    }

    private void markNotificationsAsRead() {
        if (auth.getCurrentUser() == null) return;
        String userId = auth.getCurrentUser().getUid();

        // Query for unread alerts
        db.collection("citizen_notifications")
                .document(userId)
                .collection("my_alerts")
                .whereEqualTo("isRead", false)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        // This updates the field and triggers your SnapshotListener to hide the badge
                        doc.getReference().update("isRead", true);
                    }
                });
    }

    private void navigateToTrackReportsWithSearch(String query) {
        if (getActivity() == null) return;

        // Store the search query for the Track Reports fragment to use
        Bundle args = new Bundle();
        args.putString("SEARCH_QUERY", query);
        args.putString("STATUS_FILTER", statusFilter);
        args.putBoolean("SHOW_LOST", showLost);
        args.putBoolean("SHOW_ROAD", showRoad);
        args.putBoolean("SHOW_CORRUPTION", showCorruption);
        args.putBoolean("SHOW_COMPLAINT", showComplaint);

        // Store in activity for fragment to retrieve
        if (getActivity() instanceof CitizenHostActivity) {
            ((CitizenHostActivity) getActivity()).setSearchFilterParams(args);
        }

        // Navigate to Track Reports tab
        BottomNavigationView bottomNav = getActivity().findViewById(R.id.bottom_navigation_view);
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_report);
        }

        Toast.makeText(getContext(), "Searching: " + query, Toast.LENGTH_SHORT).show();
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

            // Navigate to Track Reports with filters applied
            String query = searchBar != null ? searchBar.getText().toString().trim() : "";
            navigateToTrackReportsWithSearch(query.isEmpty() ? "" : query);

            bottomSheetDialog.dismiss();
        });

        bottomSheetDialog.show();
    }

    private void setupSearchSuggestions() {
        if (auth.getCurrentUser() == null || searchBar == null) return;
        String currentUserId = auth.getCurrentUser().getUid();

        // Fetch user's reports for suggestions
        db.collection("citizen_reports")
                .whereEqualTo("userId", currentUserId)
                .get()
                .addOnSuccessListener(snapshots -> {
                    List<String> masterSuggestions = new ArrayList<>();

                    for (DocumentSnapshot doc : snapshots) {
                        String title = doc.getString("reportTitle");
                        String reportId = doc.getId();
                        String status = doc.getString("status");
                        
                        // Get location from answers map
                        String location = "";
                        Object answersObj = doc.get("answers");
                        if (answersObj instanceof java.util.Map) {
                            java.util.Map<String, Object> answers = (java.util.Map<String, Object>) answersObj;
                            if (answers.containsKey("Location")) {
                                location = String.valueOf(answers.get("Location"));
                            }
                        }

                        if (title != null) {
                            // FORMAT: "ID | Title @ Location [Status]"
                            String cleanTitle = title.replace(" Report", "").replace(" report", "").trim();
                            String searchEntry;
                            if (!location.isEmpty()) {
                                searchEntry = String.format("%s | %s @ %s [%s]",
                                        reportId,
                                        cleanTitle,
                                        location,
                                        (status != null ? status : "Pending"));
                            } else {
                                searchEntry = String.format("%s | %s [%s]",
                                        reportId,
                                        cleanTitle,
                                        (status != null ? status : "Pending"));
                            }
                            masterSuggestions.add(searchEntry);
                        }
                    }

                    if (getContext() != null && !masterSuggestions.isEmpty()) {
                        // Smart adapter that preserves master list during filtering
                        ArrayAdapter<String> adapter = new ArrayAdapter<String>(requireContext(),
                                android.R.layout.simple_dropdown_item_1line, new ArrayList<>(masterSuggestions)) {

                            @NonNull
                            @Override
                            public android.widget.Filter getFilter() {
                                return new android.widget.Filter() {
                                    @Override
                                    protected FilterResults performFiltering(CharSequence constraint) {
                                        FilterResults results = new FilterResults();
                                        List<String> filtered = new ArrayList<>();

                                        if (constraint == null || constraint.length() == 0) {
                                            filtered.addAll(masterSuggestions);
                                        } else {
                                            String filterPattern = constraint.toString().toLowerCase().trim();

                                            // Use fuzzy matching for typo-tolerant search
                                            for (String item : masterSuggestions) {
                                                if (com.example.reportly.utils.FuzzySearch.fuzzyMatch(filterPattern, item)) {
                                                    filtered.add(item);
                                                }
                                            }
                                        }
                                        results.values = filtered;
                                        results.count = filtered.size();
                                        return results;
                                    }

                                    @Override
                                    protected void publishResults(CharSequence constraint, FilterResults results) {
                                        clear();
                                        if (results.values != null) {
                                            addAll((List<String>) results.values);
                                        }
                                        notifyDataSetChanged();
                                    }
                                };
                            }
                        };

                        searchBar.setAdapter(adapter);
                        searchBar.setThreshold(1); // Show suggestions after 1 character
                    }
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Remove Firestore listener to prevent crashes when fragment is detached
        if (notificationListener != null) {
            notificationListener.remove();
            notificationListener = null;
        }
    }
}