package com.example.reportly.admin;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.res.ResourcesCompat;

import com.bumptech.glide.Glide;
import com.example.reportly.R;
import com.example.reportly.models.CitizenReport;
import com.example.reportly.models.CryptoManager;

import java.util.Date;
import java.util.Map;

/**
 * Detailed view for Admins to review citizen reports.
 * Dynamically renders form answers and handles encrypted data and image URLs.
 */
public class AdminReportDetailsActivity extends AppCompatActivity {

    private CitizenReport report;
    private TextView tvId, tvStatus, tvReporterName, tvDate, tvTime, tvLocation;
    private LinearLayout dynamicContentContainer;
    private Button btnManageReport;
    private CryptoManager crypto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_report_details);

        crypto = new CryptoManager();

        // Setup Toolbar
        Toolbar toolbar = findViewById(R.id.toolBar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        // Handle the Back Arrow Click
        toolbar.setNavigationOnClickListener(v -> {
            // This safely closes the activity
            getOnBackPressedDispatcher().onBackPressed();
        });

        // Bind Views
        tvId = findViewById(R.id.report_id_detail);
        tvStatus = findViewById(R.id.report_status_detail);
        tvReporterName = findViewById(R.id.tvReporterName);
        tvDate = findViewById(R.id.tvReportDate);
        tvTime = findViewById(R.id.tvReportTime);
        tvLocation = findViewById(R.id.tvReportLocation);
        dynamicContentContainer = findViewById(R.id.dynamicContentContainer);
        btnManageReport = findViewById(R.id.create_report_form_button);

        // Load Data from Intent
        if (getIntent().hasExtra("REPORT_DATA")) {
            report = (CitizenReport) getIntent().getSerializableExtra("REPORT_DATA");
            populateUI();
        } else {
            Toast.makeText(this, "Error loading report details", Toast.LENGTH_SHORT).show();
            finish();
        }

        btnManageReport.setOnClickListener(v -> {
            if (report != null) {
                AdminManageReportBottomSheet bottomSheet = AdminManageReportBottomSheet.newInstance(report);
                bottomSheet.show(getSupportFragmentManager(), "ManageReportSheet");
            }
        });
    }

    private void populateUI() {
        if (report == null)
            return;

        // 1. Static Metadata (ID & Status)
        String shortId = (report.getReportId() != null && report.getReportId().length() > 8)
                ? report.getReportId().substring(0, 8)
                : "----";
        tvId.setText("ID: " + shortId);
        tvStatus.setText(report.getStatus());

        // Status Color Coding
        updateStatusStyle(report.getStatus());

        // Date & Time Formatting
        if (report.getTimestamp() > 0) {
            Date date = new Date(report.getTimestamp());
            tvDate.setText(DateFormat.format("d MMMM, yyyy", date));
            tvTime.setText(DateFormat.format("EEEE, h:mm a", date));
        }

        // 2. Dynamic Content Generation
        dynamicContentContainer.removeAllViews();

        if (report.getAnswers() != null) {

            // Note: ResourcesCompat.getFont can block UI slightly, but usually cached.
            Typeface fontBold = ResourcesCompat.getFont(this, R.font.archivo);
            Typeface fontRegular = ResourcesCompat.getFont(this, R.font.archivo);

            for (Map.Entry<String, Object> entry : report.getAnswers().entrySet()) {
                String rawQuestion = entry.getKey();
                String rawAnswer = String.valueOf(entry.getValue());

                boolean isEncrypted = rawQuestion.endsWith("_encrypted");
                final String displayQuestion = isEncrypted ? rawQuestion.replace("_encrypted", "") : rawQuestion;

                // Handle Location (Unencrypted only for header view)
                if (displayQuestion.equalsIgnoreCase("Location") && !isEncrypted) {
                    tvLocation.setText(rawAnswer);
                    tvLocation.setVisibility(View.VISIBLE);
                    continue;
                }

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
                if (fontRegular != null)
                    tvQuestion.setTypeface(fontRegular);
                tvQuestion.setPadding(0, 32, 0, 8);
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

                            if (displayQuestion.equalsIgnoreCase("Location")) {
                                tvLocation.setText(decrypted);
                                tvLocation.setVisibility(View.VISIBLE);
                            }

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

        // Optional: Open full screen on click
        imageView.setOnClickListener(v -> {
            // Future implementation: FullScreenImageActivity
        });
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
        tvAnswer.setPadding(0, 0, 0, 16);
        container.addView(tvAnswer);
    }

    private void updateStatusStyle(String status) {
        if ("Resolved".equalsIgnoreCase(status)) {
            tvStatus.setBackgroundColor(Color.parseColor("#4CAF50"));
        } else if ("Rejected".equalsIgnoreCase(status)) {
            tvStatus.setBackgroundColor(Color.parseColor("#F44336"));
        } else {
            tvStatus.setBackgroundColor(Color.parseColor("#FF9800"));
        }
        tvStatus.setTextColor(Color.WHITE);
    }
}