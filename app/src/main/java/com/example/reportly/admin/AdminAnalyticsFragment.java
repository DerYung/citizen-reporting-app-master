package com.example.reportly.admin;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.app.AlertDialog;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.example.reportly.R;
import com.github.mikephil.charting.charts.HorizontalBarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class AdminAnalyticsFragment extends Fragment {

    private PieChart pieChart;
    private LineChart lineChart;
    private FirebaseFirestore db;
    private TextView tvDateRange;
    private long startDateFilter = 0L;
    private long endDateFilter = Long.MAX_VALUE;

    // Store the data so we can re-filter without downloading again
    private QuerySnapshot lastSnapshot;

    // --- FILTER STATES (Default: All True) ---
    private boolean showLost = true, showRoad = true, showCorruption = true, showComplaint = true;

    // Colors: Green, Yellow, Red, Blue
    private final int[] CHART_COLORS = {
            Color.parseColor("#4CAF50"), // Green
            Color.parseColor("#FFC107"), // Yellow
            Color.parseColor("#F44336"), // Red
            Color.parseColor("#2196F3")  // Blue
    };

    private HorizontalBarChart feedbackBarChart;
    private View loadingIndicator;
    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipeRefresh;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.activity_admin_analytics, container, false);

        // 1. Initialize Views
        pieChart = view.findViewById(R.id.pieChart);
        lineChart = view.findViewById(R.id.lineChart);
        tvDateRange = view.findViewById(R.id.tvDateRange);
        Button btnFilters = view.findViewById(R.id.btnFilters);
        Button btnExport = view.findViewById(R.id.BtnExportData);
        feedbackBarChart = view.findViewById(R.id.feedbackBarChart);
        loadingIndicator = view.findViewById(R.id.analyticsLoading);
        
        // Pull-to-refresh setup
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        if (swipeRefresh != null) {
            swipeRefresh.setColorSchemeResources(R.color.teal);
            swipeRefresh.setOnRefreshListener(() -> {
                fetchAnalyticsData();
                loadFeedbackData();
            });
        }

        // [NEW] Find the 3-dot button
        ImageView btnMoreOptions = view.findViewById(R.id.action_more);

        // [NEW] Set the listener
        btnMoreOptions.setOnClickListener(v -> showPopupMenu(v));

        db = FirebaseFirestore.getInstance();

        // 2. Set Listeners
        tvDateRange.setOnClickListener(v -> showDatePicker(tvDateRange));
        btnFilters.setOnClickListener(v -> showFilterBottomSheet());
        btnExport.setOnClickListener(v -> exportData());



        // 3. Setup Empty Charts
        setupPieChart(new ArrayList<>(), 0);
        setupLineChart(new ArrayList<>(), new ArrayList<>());

        // 4. Fetch Data
        fetchAnalyticsData();

        loadFeedbackData();

        return view;
    }

    private void fetchAnalyticsData() {
        // Show loading
        if (loadingIndicator != null) loadingIndicator.setVisibility(View.VISIBLE);
        
        db.collection("citizen_reports").get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    // Check if fragment is still attached before updating UI
                    if (!isAdded()) return;
                    
                    // Hide loading
                    if (loadingIndicator != null) loadingIndicator.setVisibility(View.GONE);
                    
                    // Stop refresh animation
                    if (swipeRefresh != null && swipeRefresh.isRefreshing()) {
                        swipeRefresh.setRefreshing(false);
                    }
                    
                    // Save data globally so we can filter it later
                    this.lastSnapshot = queryDocumentSnapshots;
                    processData(queryDocumentSnapshots);
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    // Hide loading
                    if (loadingIndicator != null) loadingIndicator.setVisibility(View.GONE);
                    // Stop refresh animation
                    if (swipeRefresh != null && swipeRefresh.isRefreshing()) {
                        swipeRefresh.setRefreshing(false);
                    }
                    Log.e("Analytics", "Error fetching data", e);
                    Toast.makeText(getContext(), "Failed to load analytics", Toast.LENGTH_SHORT).show();
                });
    }

    private void processData(QuerySnapshot snapshot) {
        if (snapshot == null) return;

        int totalReports = snapshot.size();

        // --- BUCKETS ---
        Map<String, Integer> categoryCounts = new HashMap<>();
        categoryCounts.put("Lost Item", 0);
        categoryCounts.put("Road Incident", 0);
        categoryCounts.put("Corruption", 0);
        categoryCounts.put("Complaint", 0);

        Map<String, Integer> resolvedPerDay = new TreeMap<>();
        SimpleDateFormat dateFormat = new SimpleDateFormat("MM-dd", Locale.getDefault());

        // --- LOOP THROUGH REPORTS ---
        for (DocumentSnapshot doc : snapshot.getDocuments()) {

            String title = doc.getString("reportTitle");
            String status = doc.getString("status");
            Long timestamp = doc.getLong("timestamp");

            if (timestamp == null) continue;

            // [CHANGE 2] Apply Date Filter
            // If report is outside range, skip it entirely
            if (timestamp < startDateFilter || timestamp > endDateFilter) {
                continue;
            }

            // [CHANGE 3] Pie Chart Data (Distribution)
            if (title != null) {
                String lowerTitle = title.toLowerCase();
                if (lowerTitle.contains("lost") && showLost) categoryCounts.put("Lost Item", categoryCounts.get("Lost Item") + 1);
                else if (lowerTitle.contains("road") && showRoad) categoryCounts.put("Road Incident", categoryCounts.get("Road Incident") + 1);
                else if (lowerTitle.contains("corruption") && showCorruption) categoryCounts.put("Corruption", categoryCounts.get("Corruption") + 1);
                else if (lowerTitle.contains("complaint") && showComplaint) categoryCounts.put("Complaint", categoryCounts.get("Complaint") + 1);
            }

            // [CHANGE 4] Line Chart Data (Strictly Resolved Only)
            // We ignore the status checkboxes for the graph now
            if (status != null && status.equalsIgnoreCase("Resolved")) {
                String dateKey = dateFormat.format(new Date(timestamp));
                resolvedPerDay.put(dateKey, resolvedPerDay.getOrDefault(dateKey, 0) + 1);
            }
        }

        // --- UPDATE PIE CHART ---
        List<PieEntry> pieEntries = new ArrayList<>();
        if (showLost) addPieEntry(pieEntries, categoryCounts.get("Lost Item"), "Lost Items");
        if (showRoad) addPieEntry(pieEntries, categoryCounts.get("Road Incident"), "Road incident");
        if (showCorruption) addPieEntry(pieEntries, categoryCounts.get("Corruption"), "Corruption");
        if (showComplaint) addPieEntry(pieEntries, categoryCounts.get("Complaint"), "Complaint");

        // Recalculate total based on what passed the date filter
        int filteredTotal = 0;
        for(PieEntry e : pieEntries) filteredTotal += e.getValue();

        setupPieChart(pieEntries, filteredTotal);

        // --- UPDATE LINE CHART ---
        List<Entry> lineEntries = new ArrayList<>();
        List<String> xLabels = new ArrayList<>();
        int index = 0;

        for (Map.Entry<String, Integer> entry : resolvedPerDay.entrySet()) {
            lineEntries.add(new Entry(index, entry.getValue()));
            xLabels.add(entry.getKey());
            index++;
        }
        setupLineChart(lineEntries, xLabels);
    }

    // --- BOTTOM SHEET LOGIC ---
    private void showFilterBottomSheet() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(requireContext());
        View sheetView = getLayoutInflater().inflate(R.layout.layout_bottom_sheet_filters, null);
        bottomSheetDialog.setContentView(sheetView);

        // 1. Bind Checkboxes (Categories Only)
        CheckBox cbLost = sheetView.findViewById(R.id.cb_lost_item);
        CheckBox cbRoad = sheetView.findViewById(R.id.cb_road);
        CheckBox cbCorruption = sheetView.findViewById(R.id.cb_corruption);
        CheckBox cbComplaint = sheetView.findViewById(R.id.cb_complaint);

        Button btnApply = sheetView.findViewById(R.id.btn_apply_filters);

        // 2. Set Checkboxes to Current State (Memory)
        cbLost.setChecked(showLost);
        cbRoad.setChecked(showRoad);
        cbCorruption.setChecked(showCorruption);
        cbComplaint.setChecked(showComplaint);

        // 3. Apply Button Click
        btnApply.setOnClickListener(v -> {
            // Update Global Category Variables
            showLost = cbLost.isChecked();
            showRoad = cbRoad.isChecked();
            showCorruption = cbCorruption.isChecked();
            showComplaint = cbComplaint.isChecked();

            // Refresh Data with new filters
            processData(lastSnapshot);
            bottomSheetDialog.dismiss();
            Toast.makeText(getContext(), "Filters Applied", Toast.LENGTH_SHORT).show();
        });

        bottomSheetDialog.show();
    }

    // --- DATE PICKER LOGIC ---
    private void showDatePicker(TextView dateTextView) {
        MaterialDatePicker<androidx.core.util.Pair<Long, Long>> dateRangePicker =
                MaterialDatePicker.Builder.dateRangePicker()
                        .setTitleText("Select dates")
                        .setSelection(androidx.core.util.Pair.create(
                                MaterialDatePicker.thisMonthInUtcMilliseconds(),
                                MaterialDatePicker.todayInUtcMilliseconds()
                        ))
                        .build();

        dateRangePicker.show(getParentFragmentManager(), "DATE_PICKER");

        dateRangePicker.addOnPositiveButtonClickListener(selection -> {
            // [CHANGE 5] Save the selected dates
            startDateFilter = selection.first;
            endDateFilter = selection.second;

            // Update Text
            SimpleDateFormat simpleFormat = new SimpleDateFormat("MMM dd", Locale.getDefault());
            dateTextView.setText(simpleFormat.format(new Date(selection.first)) + " - " + simpleFormat.format(new Date(selection.second)));

            // [CHANGE 6] Reload the charts with the new date range
            processData(lastSnapshot);
        });
    }

    // --- EXPORT LOGIC ---
    // --- EXPORT LOGIC (REAL DATA) ---
    private void exportData() {
        // 1. Check if we actually have data loaded
        if (lastSnapshot == null || lastSnapshot.isEmpty()) {
            Toast.makeText(getContext(), "No data available to export", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            StringBuilder data = new StringBuilder();

            // 2. CSV Header (The columns in Excel)
            data.append("Date,Category,Title,Status\n");

            // Date Formatter for the CSV file
            SimpleDateFormat csvDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

            // 3. Loop through the actual data (Same logic as processData)
            for (DocumentSnapshot doc : lastSnapshot.getDocuments()) {
                String title = doc.getString("reportTitle");
                String status = doc.getString("status");
                Long timestamp = doc.getLong("timestamp");

                // Safety checks
                if (title == null || status == null || timestamp == null) continue;

                // --- FILTER A: DATE RANGE ---
                if (timestamp < startDateFilter || timestamp > endDateFilter) {
                    continue; // Skip reports outside the selected dates
                }

                // --- FILTER B: CATEGORY ---
                String category = "Other";
                String lowerTitle = title.toLowerCase();

                boolean matchFound = false;
                if (lowerTitle.contains("lost")) {
                    category = "Lost Item";
                    if (showLost) matchFound = true;
                }
                else if (lowerTitle.contains("road")) {
                    category = "Road Incident";
                    if (showRoad) matchFound = true;
                }
                else if (lowerTitle.contains("corruption")) {
                    category = "Corruption";
                    if (showCorruption) matchFound = true;
                }
                else if (lowerTitle.contains("complaint")) {
                    category = "Complaint";
                    if (showComplaint) matchFound = true;
                }

                // If the category is unchecked in filters, skip it
                if (!matchFound) continue;

                // 4. Format Data for CSV
                // We replace commas (,) with spaces so columns don't break in Excel
                String safeTitle = title.replace(",", " ").replace("\n", " ");
                String safeStatus = status.replace(",", " ");
                String formattedDate = csvDateFormat.format(new Date(timestamp));

                // 5. Append the Row
                data.append(formattedDate).append(",")
                        .append(category).append(",")
                        .append(safeTitle).append(",")
                        .append(safeStatus).append("\n");
            }

            // 6. Save and Share File
            String fileName = "ReportLy_Export_" + System.currentTimeMillis() + ".csv";
            File file = new File(requireContext().getCacheDir(), fileName);

            FileOutputStream fos = new FileOutputStream(file);
            fos.write(data.toString().getBytes());
            fos.flush();
            fos.close();

            // Share Intent
            Uri uri = FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".provider", file);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/csv");
            intent.putExtra(Intent.EXTRA_SUBJECT, "ReportLy Analytics Export");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Open with..."));

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // --- CHART HELPERS ---
    private void addPieEntry(List<PieEntry> list, Integer value, String label) {
        if (value != null && value > 0) {
            list.add(new PieEntry(value, label));
        }
    }

    private void setupPieChart(List<PieEntry> entries, int totalCount) {
        if (entries.isEmpty()) {
            pieChart.setNoDataText("No reports match filters");
            pieChart.clear(); // Use clear to remove old data
            pieChart.invalidate();
            return;
        }

        PieDataSet set = new PieDataSet(entries, "");
        set.setColors(CHART_COLORS);
        set.setValueTextColor(Color.WHITE);
        set.setValueTextSize(12f);
        set.setSliceSpace(3f);

        PieData data = new PieData(set);
        pieChart.setData(data);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(Color.WHITE);
        pieChart.setCenterText(totalCount + "\nReports");
        pieChart.setCenterTextSize(16f);
        pieChart.getDescription().setEnabled(false);
        pieChart.getLegend().setEnabled(false);
        pieChart.animateY(800);
        pieChart.invalidate();
    }

    private void setupLineChart(List<Entry> entries, List<String> xLabels) {
        if (entries.isEmpty()) {
            lineChart.setNoDataText("No activity matches filters");
            lineChart.clear();
            lineChart.invalidate();
            return;
        }

        LineDataSet dataSet = new LineDataSet(entries, "Reports Activity");
        dataSet.setColor(Color.parseColor("#01B7C3"));
        dataSet.setCircleColor(Color.parseColor("#01B7C3"));
        dataSet.setLineWidth(3f);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(Color.parseColor("#E0F7FA"));

        LineData lineData = new LineData(dataSet);
        lineChart.setData(lineData);

        lineChart.setTouchEnabled(true);    // Ensure touch is enabled
        lineChart.setPinchZoom(true);       // Enable "Pinch" gesture (2 fingers) to zoom in/out
        lineChart.setScaleEnabled(true);    // Allow scaling on X and Y axes

        lineChart.getDescription().setEnabled(false);
        lineChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        lineChart.getXAxis().setDrawGridLines(false);

        if (!xLabels.isEmpty()) {
            lineChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(xLabels));
        }

        lineChart.animateX(800);
        lineChart.invalidate();
    }
    private void showPopupMenu(View view) {
        // 1. Create the PopupMenu
        PopupMenu popup = new PopupMenu(requireContext(), view);

        // 2. Inflate the menu XML we created in Step 1
        popup.getMenuInflater().inflate(R.menu.menu_analytics_options, popup.getMenu());

        // 3. Handle clicks
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();

            if (id == R.id.action_refresh) {
                // RELOAD DATA
                Toast.makeText(getContext(), "Refreshing data...", Toast.LENGTH_SHORT).show();
                fetchAnalyticsData(); // Call your existing function
                return true;
            }
            else if (id == R.id.action_about) {
                // SHOW HELP DIALOG
                showHelpDialog();
                return true;
            }

            return false;
        });

        // 4. Show it
        popup.show();
    }

    // Optional: A simple dialog to explain the charts
    private void showHelpDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle("About Analytics")
                .setMessage("• The Pie Chart shows report categories (Lost, Road, etc.).\n\n• The Line Chart tracks how many reports were successfully RESOLVED over time.\n\n• Use filters to verify specific date ranges.")
                .setPositiveButton("Got it", null)
                .show();
    }

    private void loadFeedbackData() {
        FirebaseFirestore.getInstance().collection("report_feedback")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    // Check if fragment is still attached before updating UI
                    if (!isAdded()) return;
                    
                    Map<String, Integer> feedbackCounts = new HashMap<>();

                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        String type = doc.getString("feedbackType"); //
                        if (type != null) {
                            feedbackCounts.put(type, feedbackCounts.getOrDefault(type, 0) + 1);
                        }
                    }
                    displayFeedbackChart(feedbackCounts);
                });
    }

    private void displayFeedbackChart(Map<String, Integer> data) {
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int index = 0;

        for (Map.Entry<String, Integer> entry : data.entrySet()) {
            entries.add(new BarEntry(index, (float) entry.getValue()));
            labels.add(entry.getKey());
            index++;
        }

        BarDataSet dataSet = new BarDataSet(entries, "Feedback Volume");

        // --- START OF STYLING CODE ---
        // 1. Get your actual theme color
        int themeColor = androidx.core.content.ContextCompat.getColor(requireContext(), R.color.teal);
        dataSet.setColor(themeColor);
        dataSet.setValueTextColor(themeColor);
        dataSet.setValueTextSize(12f);

        // 2. Format the Chart Axes and Legend to match your UI
        feedbackBarChart.getXAxis().setDrawGridLines(false);
        feedbackBarChart.getXAxis().setPosition(com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM);
        feedbackBarChart.getXAxis().setGranularity(1f);
        feedbackBarChart.getXAxis().setLabelCount(labels.size());

        feedbackBarChart.getAxisLeft().setDrawGridLines(false);
        feedbackBarChart.getAxisRight().setEnabled(false); // Hide right axis for a cleaner look
        feedbackBarChart.getLegend().setEnabled(false);    // Matches your PieChart style
        feedbackBarChart.getDescription().setEnabled(false);
        // --- END OF STYLING CODE ---

        BarData barData = new BarData(dataSet);
        feedbackBarChart.setData(barData);

        // Set the labels (e.g., "Report Resolution", "App Experience")
        feedbackBarChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));

        feedbackBarChart.animateY(1000); // Add a smooth animation
        feedbackBarChart.invalidate(); // Refresh chart
    }
}