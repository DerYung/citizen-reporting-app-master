package com.example.reportly.admin;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import android.widget.AutoCompleteTextView;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;


import com.example.reportly.R;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class AdminDashboardFragment extends Fragment {

    public AdminDashboardFragment() {
        // Required empty public constructor
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

    }
    // 1. Declare UI Variables
    // Top Dashboard Numbers
    private TextView tvReportsToday, tvReportsMonth, tvPercentToday, tvPercentMonth;

    // Progress Bars
    private ProgressBar progressPending, progressVerified, progressResolved, progressForwarded;

    // Count Text Views (The numbers next to the bars: 57, 93, etc.)
    private TextView tvCountPending, tvCountVerified, tvCountResolved, tvCountForwarded;
    // Filter States (Default: Show everything)
    private boolean showLost = true, showRoad = true, showCorruption = true, showComplaint = true;


    // Firebase Variable
    private FirebaseFirestore db;
    private ListenerRegistration dashboardListener;
    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipeRefresh;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_admin_dashboard, container, false);

        ImageView btnMenu = view.findViewById(R.id.menu_button);
        ImageView btnNotification = view.findViewById(R.id.notification_button);
        Button btnFilter = view.findViewById(R.id.filter_button);
        AutoCompleteTextView searchBar = view.findViewById(R.id.search_bar);
        
        // Pull-to-refresh setup
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        if (swipeRefresh != null) {
            swipeRefresh.setColorSchemeResources(R.color.teal);
            swipeRefresh.setOnRefreshListener(() -> {
                // Refresh dashboard data
                setupLiveDashboard();
            });
        }

        // 1. Find the buttons
        TextView btnViewRecent = view.findViewById(R.id.btnViewRecent);
        TextView btnViewAll = view.findViewById(R.id.btnViewAll);

        // 2. Set Click Listener for "View all reports"
        if (btnViewAll != null) {
            btnViewAll.setOnClickListener(v -> {
                // Navigate to the AdminViewReportsActivity
                Intent intent = new Intent(getActivity(), AdminViewReportsActivity.class);
                intent.putExtra("REPORT_TYPE", "all"); // Pass the filter
                startActivity(intent);
            });
        }

        // 3. Set Click Listener for "View recent reports" (Optional: can point to same place for now)
        if (btnViewRecent != null) {
            btnViewRecent.setOnClickListener(v -> {
                Intent intent = new Intent(getActivity(), AdminViewReportsActivity.class);
                intent.putExtra("REPORT_TYPE", "recent"); // Pass the filter
                startActivity(intent);
            });
        }

        // 3. Menu Button -> Open Navigation Drawer
        btnMenu.setOnClickListener(v -> {
            // This assumes your MainActivity has a DrawerLayout with id "drawer_layout"
            DrawerLayout drawer = requireActivity().findViewById(R.id.drawer_layout);
            if (drawer != null) {
                drawer.openDrawer(GravityCompat.START);
            }
        });

        // 4. Notification Button -> Show Toast or Navigate
        btnNotification.setOnClickListener(v -> {

             Intent intent = new Intent(getActivity(), AdminNotificationActivity.class);
             startActivity(intent);
        });

        // 5. Search Bar -> Handle "Enter" key press
        searchBar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                String query = searchBar.getText().toString().trim();
                if (!query.isEmpty()) {
                    Toast.makeText(getContext(), "Searching: " + query, Toast.LENGTH_SHORT).show();
                    performSearch(query);
                }
                return true;
            }
            return false;
        });

        // 1. Fetch titles for suggestions
        db = FirebaseFirestore.getInstance();

// 1. Fetch data for "Smart" Suggestions
        db.collection("citizen_reports").get().addOnSuccessListener(snapshots -> {
            List<String> masterSuggestions = new ArrayList<>(); // This is our Source of Truth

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
                                (status != null ? status : "N/A"));
                    } else {
                        searchEntry = String.format("%s | %s [%s]",
                                reportId,
                                cleanTitle,
                                (status != null ? status : "N/A"));
                    }
                    masterSuggestions.add(searchEntry);
                }
            }

            if (getContext() != null) {
                // --- FIXED SMART ADAPTER ---
                // We pass a NEW ArrayList to the constructor so 'masterSuggestions' is never deleted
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
                                    filtered.addAll(masterSuggestions); // Always read from Master List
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
                                // This clears the ADAPTER'S list, but 'masterSuggestions' stays safe!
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
                searchBar.setThreshold(1); // IMPORTANT: Show suggestions after just 1 letter
            }
        });

        // 3. Handle when user clicks a suggestion
        searchBar.setOnItemClickListener((parent, view1, position, id) -> {
            String selectedText = (String) parent.getItemAtPosition(position);

            // Logic: If the string starts with an ID (contains "|"), extract the first part
            if (selectedText.contains(" | ")) {
                // Grab everything BEFORE the " | " separator
                String extractedId = selectedText.split(" \\| ")[0];
                performSearch(extractedId);
            } else {
                performSearch(selectedText);
            }
        });


        // 6. Filter Button -> Open Bottom Sheet
        btnFilter.setOnClickListener(v -> showDashboardFilterSheet());


        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 2. Initialize Firebase
        db = FirebaseFirestore.getInstance();

        // 3. Link Variables to XML IDs
        // Make sure these IDs match what you put in your XML file!

        // Top Cards
        tvReportsToday = view.findViewById(R.id.tv_reports_today);
        tvReportsMonth = view.findViewById(R.id.tv_reports_month);
        tvPercentToday = view.findViewById(R.id.tv_percent_today);
        tvPercentMonth = view.findViewById(R.id.tv_percent_month);

        // Progress Bars
        progressPending = view.findViewById(R.id.progress_pending);
        progressVerified = view.findViewById(R.id.progress_verified);
        progressResolved = view.findViewById(R.id.progress_resolved);
        progressForwarded = view.findViewById(R.id.progress_forwarded);

        // Counts next to Bars
        tvCountPending = view.findViewById(R.id.tv_count_pending);
        tvCountVerified = view.findViewById(R.id.tv_count_verified);
        tvCountResolved = view.findViewById(R.id.tv_count_resolved);
        tvCountForwarded = view.findViewById(R.id.tv_count_forwarded);

        //Buttons
        View btnViewRecent = view.findViewById(R.id.btnViewRecent);
        View btnViewAll = view.findViewById(R.id.btnViewAll);

        // --- 2. ADD CLICK LISTENER FOR "RECENT" ---
        if (btnViewRecent != null) {
            btnViewRecent.setOnClickListener(v -> {
                Intent intent = new Intent(getActivity(), AdminViewReportsActivity.class);
                intent.putExtra("REPORT_TYPE", "recent");
                startActivity(intent);
            });
        }

        // --- 3. ADD CLICK LISTENER FOR "ALL" ---
        if (btnViewAll != null) {
            btnViewAll.setOnClickListener(v -> {
                Intent intent = new Intent(getActivity(), AdminViewReportsActivity.class);
                intent.putExtra("REPORT_TYPE", "all");
                startActivity(intent);
            });
        }

        // 4. Start the Live Data Listener
        setupLiveDashboard();

    }

    private void setupLiveDashboard() {
        // --- FORCE MALAYSIA TIME ZONE ---
        // This ensures "Midnight" is always 12:00 AM in Malaysia, not the user's local time.
        java.util.TimeZone malaysiaTime = java.util.TimeZone.getTimeZone("Asia/Kuala_Lumpur");

        // 1. QUERY BOUNDARY
        Calendar queryCal = Calendar.getInstance(malaysiaTime); // <--- ADD TIMEZONE HERE
        queryCal.add(Calendar.DAY_OF_YEAR, -40);
        long safeQueryStart = queryCal.getTimeInMillis();

        dashboardListener = db.collection("citizen_reports")
                .whereGreaterThanOrEqualTo("timestamp", safeQueryStart)
                .addSnapshotListener((value, error) -> {
                    // Check if fragment is still attached before updating UI
                    if (!isAdded()) return;
                    
                    if (error != null) {
                        Log.e("AdminDashboard", "Listen failed.", error);
                        return;
                    }

                    if (value != null) {
                        // --- RECALCULATE TIME BUCKETS (IN MALAYSIA TIME) ---
                        Calendar cal = Calendar.getInstance(malaysiaTime);

                        // A. Start of TODAY (Midnight Malaysia Time)
                        cal.set(Calendar.HOUR_OF_DAY, 0);
                        cal.set(Calendar.MINUTE, 0);
                        cal.set(Calendar.SECOND, 0);
                        cal.set(Calendar.MILLISECOND, 0);
                        long startToday = cal.getTimeInMillis();

                        // B. Start of 7 DAYS AGO (for 7-day average)
                        cal.add(Calendar.DAY_OF_YEAR, -7);
                        long start7DaysAgo = cal.getTimeInMillis();

                        // C. Start of THIS MONTH
                        cal = Calendar.getInstance(malaysiaTime);
                        cal.set(Calendar.DAY_OF_MONTH, 1);
                        cal.set(Calendar.HOUR_OF_DAY, 0);
                        cal.set(Calendar.MINUTE, 0);
                        cal.set(Calendar.SECOND, 0);
                        cal.set(Calendar.MILLISECOND, 0);
                        long startThisMonth = cal.getTimeInMillis();
                        
                        // D. Current day of month (for same-period comparison)
                        int currentDayOfMonth = Calendar.getInstance(malaysiaTime).get(Calendar.DAY_OF_MONTH);

                        // E. Start of LAST MONTH
                        cal.add(Calendar.MONTH, -1);
                        long startLastMonth = cal.getTimeInMillis();
                        
                        // F. Same period end in last month (day X of last month)
                        cal.set(Calendar.DAY_OF_MONTH, Math.min(currentDayOfMonth, cal.getActualMaximum(Calendar.DAY_OF_MONTH)));
                        cal.set(Calendar.HOUR_OF_DAY, 23);
                        cal.set(Calendar.MINUTE, 59);
                        long samePeriodLastMonthEnd = cal.getTimeInMillis();

                        // Initialize Counters
                        int countToday = 0;
                        int countLast7Days = 0; // For 7-day average
                        int countThisMonth = 0;
                        int countLastMonthSamePeriod = 0; // Same period comparison

                        int countPending = 0, countVerified = 0, countResolved = 0, countForwarded = 0;

                        for (DocumentSnapshot doc : value) {
                            Long timestamp = doc.getLong("timestamp");
                            if (timestamp == null) continue;

                            String title = doc.getString("reportTitle");
                            boolean isVisible = false;

                            if (title != null) {
                                String lowerTitle = title.toLowerCase();
                                if (lowerTitle.contains("lost") && showLost) isVisible = true;
                                else if (lowerTitle.contains("road") && showRoad) isVisible = true;
                                else if (lowerTitle.contains("corruption") && showCorruption) isVisible = true;
                                else if (lowerTitle.contains("complaint") && showComplaint) isVisible = true;
                                else if (!lowerTitle.contains("lost") && !lowerTitle.contains("road") && !lowerTitle.contains("corruption") && !lowerTitle.contains("complaint")) isVisible = true;
                            }

                            if (!isVisible) continue;

                            // --- STRICT BUCKETING ---

                            // 1. TODAY CHECK
                            if (timestamp >= startToday) {
                                countToday++;
                            }
                            
                            // 2. LAST 7 DAYS CHECK (for calculating average)
                            if (timestamp >= start7DaysAgo && timestamp < startToday) {
                                countLast7Days++;
                            }

                            // 3. THIS MONTH CHECK
                            if (timestamp >= startThisMonth) {
                                countThisMonth++;

                                String status = doc.getString("status");
                                if (status != null) {
                                    switch (status.trim()) {
                                        case "Pending": countPending++; break;
                                        case "In Process": countVerified++; break;
                                        case "Resolved": countResolved++; break;
                                        case "Forwarded": countForwarded++; break;
                                        case "Rejected": countResolved++; break;
                                    }
                                }
                            }
                            // 4. SAME PERIOD LAST MONTH CHECK (fair comparison)
                            else if (timestamp >= startLastMonth && timestamp <= samePeriodLastMonthEnd) {
                                countLastMonthSamePeriod++;
                            }
                        }

                        // Calculate 7-day daily average
                        int avg7Day = countLast7Days / 7;

                        // Update UI
                        if (tvReportsMonth != null) {
                            tvReportsMonth.setText(String.valueOf(countThisMonth));
                            tvReportsToday.setText(String.valueOf(countToday));

                            tvCountPending.setText(String.valueOf(countPending));
                            tvCountVerified.setText(String.valueOf(countVerified));
                            tvCountResolved.setText(String.valueOf(countResolved));
                            tvCountForwarded.setText(String.valueOf(countForwarded));

                            if (countThisMonth > 0) {
                                progressPending.setProgress((countPending * 100) / countThisMonth);
                                progressVerified.setProgress((countVerified * 100) / countThisMonth);
                                progressResolved.setProgress((countResolved * 100) / countThisMonth);
                                progressForwarded.setProgress((countForwarded * 100) / countThisMonth);
                            }

                            // Compare today vs 7-day average
                            updatePercentageView(tvPercentToday, countToday, avg7Day);
                            // Compare this month vs same period last month
                            updatePercentageView(tvPercentMonth, countThisMonth, countLastMonthSamePeriod);
                        }
                        
                        // Stop refresh animation
                        if (swipeRefresh != null && swipeRefresh.isRefreshing()) {
                            swipeRefresh.setRefreshing(false);
                        }
                    }
                });
    }

    // --- HELPER METHOD ---
// This calculates the math and sets the text color (Green/Red)
    private void updatePercentageView(TextView tv, int current, int previous) {
        if (tv == null || !isAdded()) return;

        if (previous == 0) {
            // Avoid dividing by zero. If previous was 0, any growth is "100%"
            if (current > 0) {
                tv.setText("100% ↑");
                tv.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
            } else {
                tv.setText("0% -"); // No change
                tv.setTextColor(getResources().getColor(android.R.color.darker_gray));
            }
            return;
        }

        // Math: ((New - Old) / Old) * 100
        double change = ((double)(current - previous) / previous) * 100;

        // Format to 1 decimal place (e.g., 12.5)
        String formatted = String.format("%.1f", Math.abs(change));

        if (change > 0) {
            tv.setText(formatted + "% ↑"); // Up Arrow
            tv.setTextColor(getResources().getColor(android.R.color.holo_green_light));
        } else if (change < 0) {
            tv.setText(formatted + "% ↓"); // Down Arrow
            tv.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        } else {
            tv.setText("0% -");
            tv.setTextColor(getResources().getColor(android.R.color.darker_gray));
        }
    }
    private void showDashboardFilterSheet() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(requireContext());
        View sheetView = getLayoutInflater().inflate(R.layout.layout_bottom_sheet_filters, null);
        bottomSheetDialog.setContentView(sheetView);

        // 1. Bind Checkboxes
        android.widget.CheckBox cbLost = sheetView.findViewById(R.id.cb_lost_item);
        android.widget.CheckBox cbRoad = sheetView.findViewById(R.id.cb_road);
        android.widget.CheckBox cbCorruption = sheetView.findViewById(R.id.cb_corruption);
        android.widget.CheckBox cbComplaint = sheetView.findViewById(R.id.cb_complaint);

        // 2. Set Current State
        cbLost.setChecked(showLost);
        cbRoad.setChecked(showRoad);
        cbCorruption.setChecked(showCorruption);
        cbComplaint.setChecked(showComplaint);

        Button btnApply = sheetView.findViewById(R.id.btn_apply_filters);
        btnApply.setOnClickListener(v -> {
            // 3. Save Selection
            showLost = cbLost.isChecked();
            showRoad = cbRoad.isChecked();
            showCorruption = cbCorruption.isChecked();
            showComplaint = cbComplaint.isChecked();

            // 4. Refresh Dashboard Data
            // We re-run the setup to apply the new filters to the counts
            setupLiveDashboard();

            Toast.makeText(getContext(), "Dashboard Updated", Toast.LENGTH_SHORT).show();
            bottomSheetDialog.dismiss();
        });

        bottomSheetDialog.show();
    }

    // --- HELPER: PERFORM SEARCH ---
    private void performSearch(String query) {
        // Navigate to the Report List and pass the search text
        Intent intent = new Intent(getActivity(), AdminViewReportsActivity.class);
        intent.putExtra("SEARCH_QUERY", query);
        startActivity(intent);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Remove Firestore listener to prevent crashes when fragment is detached
        if (dashboardListener != null) {
            dashboardListener.remove();
            dashboardListener = null;
        }
    }

}