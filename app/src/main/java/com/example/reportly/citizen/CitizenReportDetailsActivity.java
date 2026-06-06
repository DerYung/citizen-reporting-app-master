package com.example.reportly.citizen;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.example.reportly.R;
import com.example.reportly.models.CitizenReport;
import com.example.reportly.models.ReportUpdate; // Import Model

import java.util.Date;
import java.util.List;
import java.util.Map;

public class CitizenReportDetailsActivity extends AppCompatActivity {

    private CitizenReport report;
    private TextView tvTitle, tvDate, tvStatus;
    private LinearLayout dynamicContentContainer, historyContainer; // Added history container

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_citizen_report_details);

        Toolbar toolbar = findViewById(R.id.toolBar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(true);
            getSupportActionBar().setTitle("Report Details");
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // Bind Views
        tvTitle = findViewById(R.id.tvTitle);
        tvDate = findViewById(R.id.tvDate);
        tvStatus = findViewById(R.id.tvStatus);
        dynamicContentContainer = findViewById(R.id.dynamicContentContainer);
        historyContainer = findViewById(R.id.historyContainer); // Bind History

        if (getIntent().hasExtra("REPORT_DATA")) {
            report = (CitizenReport) getIntent().getSerializableExtra("REPORT_DATA");
            populateUI();
        } else {
            Toast.makeText(this, "Error loading report", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void populateUI() {
        if (report == null)
            return;

        // 1. Basic Info
        tvTitle.setText(report.getReportTitle());

        if (report.getTimestamp() > 0) {
            String date = DateFormat.format("MMM dd, yyyy • h:mm a", new Date(report.getTimestamp())).toString();
            tvDate.setText(date);
        }

        // 2. Status Badge
        String status = report.getStatus();
        tvStatus.setText(status);
        if ("Pending".equalsIgnoreCase(status)) {
            tvStatus.setBackgroundColor(Color.parseColor("#FF9800"));
        } else if ("Resolved".equalsIgnoreCase(status)) {
            tvStatus.setBackgroundColor(Color.parseColor("#4CAF50"));
        } else if ("Rejected".equalsIgnoreCase(status)) {
            tvStatus.setBackgroundColor(Color.parseColor("#F44336"));
        } else if ("In Process".equalsIgnoreCase(status)) {
            tvStatus.setBackgroundColor(Color.parseColor("#03A9F4"));
        } else {
            tvStatus.setBackgroundColor(Color.GRAY);
        }

        // 3. --- HISTORY TIMELINE LOGIC ---
        historyContainer.removeAllViews();
        List<ReportUpdate> history = report.getUpdateHistory();

        if (history != null && !history.isEmpty()) {
            // Sort by newest first
            history.sort((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));

            for (ReportUpdate update : history) {
                // Inflate the single item layout
                View updateView = getLayoutInflater().inflate(R.layout.item_report_update_history, null);

                TextView historyStatus = updateView.findViewById(R.id.historyStatus);
                TextView historyComment = updateView.findViewById(R.id.historyComment);
                TextView historyDate = updateView.findViewById(R.id.historyDate);

                historyStatus.setText(update.getStatus());
                historyComment.setText(update.getComment());

                String date = DateFormat.format("MMM dd • h:mm a", new Date(update.getTimestamp())).toString();
                historyDate.setText(date);

                // Hide comment if empty
                if (update.getComment() == null || update.getComment().trim().isEmpty()) {
                    historyComment.setVisibility(View.GONE);
                }

                historyContainer.addView(updateView);
            }
        } else {
            // Optional: Show "No updates yet" text if list is empty
            TextView noUpdates = new TextView(this);
            noUpdates.setText("No updates from admin yet.");
            noUpdates.setTextColor(Color.GRAY);
            historyContainer.addView(noUpdates);
        }

        // 4. Dynamic Content (Q&A Loop)
        dynamicContentContainer.removeAllViews();
        if (report.getAnswers() != null) {

            // Initialize CryptoManager
            com.example.reportly.models.CryptoManager crypto = new com.example.reportly.models.CryptoManager();
            Typeface fontBold = ResourcesCompat.getFont(this, R.font.actor); // Kept original font choice

            for (Map.Entry<String, Object> entry : report.getAnswers().entrySet()) {
                String rawQuestion = entry.getKey();
                String rawAnswer = String.valueOf(entry.getValue());

                boolean isEncrypted = rawQuestion.endsWith("_encrypted");
                final String displayQuestion = isEncrypted ? rawQuestion.replace("_encrypted", "") : rawQuestion;

                // Create a container for this pair to maintain order
                LinearLayout pairContainer = new LinearLayout(this);
                pairContainer.setOrientation(LinearLayout.VERTICAL);
                pairContainer.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                dynamicContentContainer.addView(pairContainer);

                // Question Label
                TextView tvQuestion = new TextView(this);
                tvQuestion.setText(displayQuestion);
                tvQuestion.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                tvQuestion.setTextColor(Color.GRAY);
                if (fontBold != null)
                    tvQuestion.setTypeface(fontBold);
                tvQuestion.setPadding(0, 16, 0, 4);
                pairContainer.addView(tvQuestion);

                if (isEncrypted) {
                    // Show Placeholder
                    TextView tvPlaceholder = new TextView(this);
                    tvPlaceholder.setText("Decrypting...");
                    tvPlaceholder.setTextColor(Color.BLUE);
                    tvPlaceholder.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                    tvPlaceholder.setPadding(0, 0, 0, 16);
                    pairContainer.addView(tvPlaceholder);

                    // Async Decrypt
                    crypto.decryptAsync(rawAnswer).addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            String decrypted = task.getResult();
                            // Remove placeholder and add real content
                            pairContainer.removeView(tvPlaceholder);

                            if (isImageUrl(decrypted)) {
                                addDynamicImage(decrypted, pairContainer);
                            } else {
                                addDynamicText(decrypted, fontBold, pairContainer);
                            }

                        } else {
                            tvPlaceholder.setText("[Decryption Failed]");
                            tvPlaceholder.setTextColor(Color.RED);
                        }
                    });
                } else {
                    // Not encrypted
                    if (isImageUrl(rawAnswer)) {
                        addDynamicImage(rawAnswer, pairContainer);
                    } else {
                        addDynamicText(rawAnswer, fontBold, pairContainer);
                    }
                }
            }
        }
    }

    /**
     * Helper to check if a string is a Firebase Storage URL
     */
    private boolean isImageUrl(String text) {
        return text != null && text.startsWith("http") &&
                (text.contains("firebasestorage") || text.contains(".jpg") || text.contains(".png"));
    }

    /**
     * Dynamically adds an ImageView and loads the photo via Glide
     */
    private void addDynamicImage(String url, LinearLayout container) {
        ImageView imageView = new ImageView(this);

        // Setup layout parameters (Match width, fixed height)
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                800 // height in pixels
        );
        params.setMargins(0, 8, 0, 16);
        imageView.setLayoutParams(params);
        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        imageView.setBackgroundColor(Color.LTGRAY); // Placeholder background

        container.addView(imageView);

        // Load image from Firebase URL
        Glide.with(this)
                .load(url)
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.stat_notify_error)
                .into(imageView);
    }

    /**
     * Dynamically adds a TextView for standard answers
     */
    private void addDynamicText(String text, Typeface typeface, LinearLayout container) {
        TextView tvAnswer = new TextView(this);
        tvAnswer.setText(text);
        tvAnswer.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tvAnswer.setTextColor(Color.BLACK);
        if (typeface != null)
            tvAnswer.setTypeface(typeface);
        tvAnswer.setPadding(0, 0, 0, 24);
        container.addView(tvAnswer);
    }
}