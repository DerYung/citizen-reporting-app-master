package com.example.reportly.citizen;

import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import com.example.reportly.R;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class CitizenFeedback extends AppCompatActivity {

    private AutoCompleteTextView dropdownFeedbackType;
    private String latestReportId;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_citizen_feedback);

        // 1. Get the ID from the Intent
        latestReportId = getIntent().getStringExtra("REPORT_ID");

        // 2. Setup Back Button
        Toolbar toolbar = findViewById(R.id.toolBar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // 3. Setup Dropdown
        dropdownFeedbackType = findViewById(R.id.feedback_type_dropdown);
        String[] feedbackTypes = {"Report Resolution", "App Experience", "Technical Issue", "Other"};

        // Use the dropdown_item layout we discussed earlier
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.dropdown_item, feedbackTypes);
        dropdownFeedbackType.setAdapter(adapter);

        // 4. Submit Logic
        Button submitBtn = findViewById(R.id.submit_button);
        submitBtn.setOnClickListener(v -> submitFeedback());
    }

    private void submitFeedback() {
        // 1. Capture inputs from views
        String type = dropdownFeedbackType.getText().toString();
        com.google.android.material.textfield.TextInputEditText etReportId = findViewById(R.id.et_report_id_optional);
        com.google.android.material.textfield.TextInputEditText etComment = findViewById(R.id.et_feedback_comment);

        String manualReportId = etReportId.getText().toString().trim();
        String comment = etComment.getText().toString().trim();

        // 2. Validation
        if (type.isEmpty() || comment.isEmpty()) {
            Toast.makeText(this, "Please fill in type and comment", Toast.LENGTH_SHORT).show();
            return;
        }

        // Use latestReportId from intent if manual field is empty
        String finalReportId = manualReportId.isEmpty() ? latestReportId : manualReportId;

        // 3. Prepare Feedback Data
        Map<String, Object> feedback = new HashMap<>();
        feedback.put("feedbackType", type);
        feedback.put("targetReportId", finalReportId);
        feedback.put("comment", comment);
        feedback.put("timestamp", System.currentTimeMillis());
        feedback.put("userId", com.google.firebase.auth.FirebaseAuth.getInstance().getUid());

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // 4. Double-Step Save and Update
        db.collection("report_feedback")
                .add(feedback)
                .addOnSuccessListener(documentReference -> {
                    // Update the report document to add the 'feedbackSubmitted' field
                    db.collection("citizen_reports").document(finalReportId)
                            .update("feedbackSubmitted", true)
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Feedback Submitted!", Toast.LENGTH_SHORT).show();
                                finish(); // Return to Dashboard
                            })
                            .addOnFailureListener(e -> {
                                Log.e("Feedback", "Failed to lock report: " + e.getMessage());
                                finish();
                            });
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}