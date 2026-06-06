package com.example.reportly.citizen;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.reportly.R;
import com.example.reportly.models.FormTemplate;
import com.example.reportly.models.CitizenReport;
import com.example.reportly.models.CryptoManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class CitizenReportFillActivity extends AppCompatActivity {

    // --- UI Components ---
    private TextView tvReportTitle, tvSectionTitle, tvPageIndicator;
    private LinearLayout formContainer;
    private ImageView btnPrev, btnNext;
    private Button btnSubmit;

    // --- Data Variables ---
    private FormTemplate template;
    private int currentSectionIndex = 0;

    // Stores answers: Key = Question Title, Value = Answer (String)
    private final Map<String, Object> collectedAnswers = new HashMap<>();
    private final Map<String, Boolean> sensitiveQuestions = new HashMap<>(); // Track which questions are sensitive

    // --- Firebase ---
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private FirebaseStorage storage;

    // --- Location Handling ---
    private TextView activeLocationTextView; // Tracks which view to update after map selection
    private ActivityResultLauncher<Intent> mapPickerLauncher;

    // --- Image Handling ---
    private String activeImageQuestionTitle = null;
    private View activeImageContainerView = null;
    private ActivityResultLauncher<String> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_citizen_report_fill);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        storage = FirebaseStorage.getInstance();

        initViews();

        // 1. Setup Image Picker Launcher
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null && activeImageContainerView != null && activeImageQuestionTitle != null) {
                        uploadImageToFirebase(uri, activeImageContainerView, activeImageQuestionTitle);
                    }
                });

        // 2. Setup Map Picker Launcher (Receives result from MapPickerActivity)
        mapPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        String locationAddress = result.getData().getStringExtra("picked_location");
                        if (activeLocationTextView != null && locationAddress != null) {
                            activeLocationTextView.setText(locationAddress);
                            activeLocationTextView.setTextColor(Color.BLACK);
                        }
                    }
                });

        // 3. Load Form Data
        if (getIntent().hasExtra("selected_form")) {
            try {
                template = (FormTemplate) getIntent().getSerializableExtra("selected_form");
                if (template != null) {
                    tvReportTitle.setText(template.getFormTitle());
                    if (template.getSections() != null && !template.getSections().isEmpty()) {
                        loadSection(0);
                    }
                } else {
                    Toast.makeText(this, "Error: Form data missing.", Toast.LENGTH_SHORT).show();
                    finish();
                }
            } catch (Exception e) {
                Log.e("FillError", "Error loading form", e);
                finish();
            }
        }
    }

    private void initViews() {
        Toolbar toolbar = findViewById(R.id.toolBar);
        toolbar.setNavigationOnClickListener(v -> finish());

        tvReportTitle = findViewById(R.id.tvReportTitle);
        tvSectionTitle = findViewById(R.id.tvSectionTitle);
        tvPageIndicator = findViewById(R.id.tvPageIndicator);
        formContainer = findViewById(R.id.formContainer);
        btnPrev = findViewById(R.id.btnPrevPage);
        btnNext = findViewById(R.id.btnNextPage);
        btnSubmit = findViewById(R.id.btnSubmitReport);

        btnPrev.setOnClickListener(v -> {
            if (currentSectionIndex > 0) {
                saveCurrentPageAnswers();
                loadSection(currentSectionIndex - 1);
            }
        });

        btnNext.setOnClickListener(v -> {
            if (template != null && currentSectionIndex < template.getSections().size() - 1) {
                saveCurrentPageAnswers();
                loadSection(currentSectionIndex + 1);
            }
        });

        btnSubmit.setOnClickListener(v -> {
            saveCurrentPageAnswers();
            submitReportToFirebase();
        });
    }

    // --- CORE LOGIC: Save Data from Views to Map ---
    private void saveCurrentPageAnswers() {
        if (template == null || template.getSections().isEmpty())
            return;

        for (int i = 0; i < formContainer.getChildCount(); i++) {
            View view = formContainer.getChildAt(i);
            Object tag = view.getTag();

            if (!(tag instanceof FormTemplate.Question))
                continue;

            FormTemplate.Question question = (FormTemplate.Question) tag;
            String answer = "";
            String type = question.getType();

            // Skip IMAGE (saved on upload)
            if (type.equalsIgnoreCase("IMAGE"))
                continue;

            if (type.equalsIgnoreCase("MCQ") || type.equalsIgnoreCase("Multiple Choice")) {
                RadioGroup rg = view.findViewById(R.id.radioGroupOptions);
                int selectedId = rg.getCheckedRadioButtonId();
                if (selectedId != -1) {
                    RadioButton rb = view.findViewById(selectedId);
                    answer = rb.getText().toString();
                }
            } else if (type.equalsIgnoreCase("Date") || type.equalsIgnoreCase("Date & Time")) {
                TextView tvDate = view.findViewById(R.id.tvDateValue);
                TextView tvTime = view.findViewById(R.id.tvTimeValue);
                String d = tvDate.getText().toString();
                String t = tvTime.getText().toString();
                if (!d.contains("Choose") && !t.contains("Choose"))
                    answer = d + " " + t;
                else if (!d.contains("Choose"))
                    answer = d;
            } else if (type.equalsIgnoreCase("Location")) {
                TextView tvLoc = view.findViewById(R.id.tvLocationValue);
                String loc = tvLoc.getText().toString();
                if (!loc.contains("Choose"))
                    answer = loc;
            } else {
                // Text Input
                EditText et = view.findViewById(R.id.etUserAnswer);
                if (et != null)
                    answer = et.getText().toString();
            }

            if (!TextUtils.isEmpty(answer)) {
                collectedAnswers.put(question.getTitle(), answer);
                sensitiveQuestions.put(question.getTitle(), question.isSensitive()); // Track sensitivity
            }
        }
    }

    // --- CORE LOGIC: Submit to Firestore ---
    private void submitReportToFirebase() {
        btnSubmit.setEnabled(false);
        btnSubmit.setText("Submitting...");

        String userId = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : "Anonymous";

        // Encrypt sensitive answers ASYNC
        CryptoManager crypto = new CryptoManager();
        Map<String, Object> finalAnswers = new HashMap<>();
        List<Task<Void>> encryptionTasks = new ArrayList<>();

        for (Map.Entry<String, Object> entry : collectedAnswers.entrySet()) {
            String questionTitle = entry.getKey();
            Object answer = entry.getValue();

            // Check if this question is marked as sensitive
            Boolean isSensitive = sensitiveQuestions.get(questionTitle);
            if (isSensitive != null && isSensitive && answer instanceof String) {
                // Encrypt sensitive data
                Task<Void> task = crypto.encryptAsync((String) answer)
                        .continueWithTask(encryptionTask -> {
                            if (encryptionTask.isSuccessful()) {
                                String encryptedAnswer = encryptionTask.getResult();
                                finalAnswers.put(questionTitle + "_encrypted", encryptedAnswer);
                            } else {
                                Log.e("Encryption", "Failed for " + questionTitle, encryptionTask.getException());
                                // Fallback: save as plain text
                                finalAnswers.put(questionTitle, answer);
                            }
                            return Tasks.forResult(null);
                        });
                encryptionTasks.add(task);
            } else {
                // Keep as plain text
                finalAnswers.put(questionTitle, answer);
            }
        }

        // Wait for ALL encryption tasks to complete
        Tasks.whenAll(encryptionTasks).addOnCompleteListener(task -> {
            CitizenReport report = new CitizenReport(
                    template.getFormId(),
                    template.getFormTitle(),
                    userId,
                    finalAnswers, // Contains mixed plain and encrypted answers
                    template.getOrganizationId());

            // Manual Setters
            report.setTimestamp(System.currentTimeMillis());
            report.setStatus("Pending");

            saveReportToFirestore(report);
        });
    }

    private void saveReportToFirestore(CitizenReport report) {
        db.collection("citizen_reports")
                .add(report)
                .addOnSuccessListener(documentReference -> {

                    Map<String, Object> notification = new HashMap<>();
                    notification.put("title", "New Report Received");
                    // Use the actual form title so Admin knows what it is!
                    notification.put("message", "New submission for: " + template.getFormTitle());
                    notification.put("timestamp", System.currentTimeMillis());
                    notification.put("isRead", false);
                    notification.put("reportId", documentReference.getId());
                    // This line AUTOMATICALLY creates the "admin_notifications" collection if it
                    // doesn't exist
                    db.collection("admin_notifications").add(notification)
                            .addOnFailureListener(e -> Log.e("Notification", "Failed to send", e));

                    Toast.makeText(this, "Report Submitted Successfully!", Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Log.e("Firestore", "Error submitting report", e);
                    Toast.makeText(this, "Failed to submit: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("SUBMIT REPORT");
                });
    }

    // --- SECTION LOADING ---
    private void loadSection(int index) {
        currentSectionIndex = index;
        int totalSections = template.getSections().size();

        FormTemplate.Section section = template.getSections().get(index);
        tvSectionTitle.setText(section.getTitle());
        tvPageIndicator.setText((index + 1) + " / " + totalSections);

        updateArrowState(btnPrev, index > 0);
        updateArrowState(btnNext, index < totalSections - 1);

        formContainer.removeAllViews();

        int questionNum = 1;
        List<FormTemplate.Question> questions = section.getQuestions();

        if (questions != null) {
            for (FormTemplate.Question question : questions) {
                String type = question.getType();

                if (type.equalsIgnoreCase("MCQ") || type.equalsIgnoreCase("Multiple Choice")) {
                    addMcqView(question, questionNum++);
                } else if (type.equalsIgnoreCase("Date") || type.equalsIgnoreCase("Date & Time")) {
                    addDateTimeView(question, questionNum++);
                } else if (type.equalsIgnoreCase("Location")) {
                    addLocationView(question, questionNum++);
                } else if (type.equalsIgnoreCase("IMAGE")) {
                    addImageView(question, questionNum++);
                } else {
                    addTextView(question, questionNum++);
                }
            }
        }
    }

    private void updateArrowState(ImageView arrow, boolean isEnabled) {
        arrow.setEnabled(isEnabled);
        arrow.setAlpha(isEnabled ? 1.0f : 0.3f);
    }

    // =========================================================================
    // VIEW GENERATORS
    // =========================================================================

    private void addTextView(FormTemplate.Question question, int number) {
        View view = LayoutInflater.from(this).inflate(R.layout.item_citizen_fill_text, formContainer, false);
        view.setTag(question);

        ((TextView) view.findViewById(R.id.tvNumber)).setText(number + ". ");
        ((TextView) view.findViewById(R.id.tvQuestionTitle)).setText(question.getTitle());
        EditText etAnswer = view.findViewById(R.id.etUserAnswer);
        etAnswer.setHint("Enter " + question.getTitle().toLowerCase() + "...");

        if (collectedAnswers.containsKey(question.getTitle())) {
            etAnswer.setText((String) collectedAnswers.get(question.getTitle()));
        }
        formContainer.addView(view);
    }

    private void addMcqView(FormTemplate.Question question, int number) {
        View view = LayoutInflater.from(this).inflate(R.layout.item_citizen_fill_mcq, formContainer, false);
        view.setTag(question);

        ((TextView) view.findViewById(R.id.tvNumber)).setText(number + ". ");
        ((TextView) view.findViewById(R.id.tvQuestionTitle)).setText(question.getTitle());
        RadioGroup rg = view.findViewById(R.id.radioGroupOptions);

        String existingAnswer = (String) collectedAnswers.get(question.getTitle());

        if (question.getOptions() != null) {
            for (String optionText : question.getOptions()) {
                RadioButton rb = new RadioButton(this);
                rb.setText(optionText);
                rb.setTextSize(16);
                rb.setPadding(0, 16, 0, 16);
                rg.addView(rb);
                if (optionText.equals(existingAnswer))
                    rb.setChecked(true);
            }
        }
        formContainer.addView(view);
    }

    private void addDateTimeView(FormTemplate.Question question, int number) {
        View view = LayoutInflater.from(this).inflate(R.layout.item_citizen_fill_datetime, formContainer, false);
        view.setTag(question);

        ((TextView) view.findViewById(R.id.tvNumber)).setText(number + ". ");
        ((TextView) view.findViewById(R.id.tvQuestionTitle)).setText(question.getTitle());

        final TextView tvDateVal = view.findViewById(R.id.tvDateValue);
        final TextView tvTimeVal = view.findViewById(R.id.tvTimeValue);

        if (collectedAnswers.containsKey(question.getTitle())) {
            String fullTime = (String) collectedAnswers.get(question.getTitle());
            tvDateVal.setText(fullTime);
            tvDateVal.setTextColor(Color.BLACK);
        }

        view.findViewById(R.id.btnPickDate).setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            new DatePickerDialog(this, (d, year, month, day) -> {
                tvDateVal.setText(day + "/" + (month + 1) + "/" + year);
                tvDateVal.setTextColor(Color.BLACK);
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });

        view.findViewById(R.id.btnPickTime).setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            new TimePickerDialog(this, (t, hour, minute) -> {
                String amPm = (hour >= 12) ? "PM" : "AM";
                int hour12 = (hour > 12) ? hour - 12 : (hour == 0 ? 12 : hour);
                tvTimeVal.setText(String.format(Locale.getDefault(), "%02d:%02d %s", hour12, minute, amPm));
                tvTimeVal.setTextColor(Color.BLACK);
            }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), false).show();
        });
        formContainer.addView(view);
    }

    // --- Updated for Map Picker ---
    private void addLocationView(FormTemplate.Question question, int number) {
        View view = LayoutInflater.from(this).inflate(R.layout.item_citizen_fill_location, formContainer, false);
        view.setTag(question);

        ((TextView) view.findViewById(R.id.tvNumber)).setText(number + ". ");
        ((TextView) view.findViewById(R.id.tvQuestionTitle)).setText(question.getTitle());
        final TextView tvLocVal = view.findViewById(R.id.tvLocationValue);

        if (collectedAnswers.containsKey(question.getTitle())) {
            tvLocVal.setText((String) collectedAnswers.get(question.getTitle()));
            tvLocVal.setTextColor(Color.BLACK);
        }

        view.findViewById(R.id.btnPickLocation).setOnClickListener(v -> {
            activeLocationTextView = tvLocVal;
            // Launch the OpenStreetMap Activity
            Intent intent = new Intent(CitizenReportFillActivity.this, MapPickerActivity.class);
            mapPickerLauncher.launch(intent);
        });
        formContainer.addView(view);
    }

    // --- Image View Generator ---
    private void addImageView(FormTemplate.Question question, int number) {
        View view = LayoutInflater.from(this).inflate(R.layout.item_citizen_fill_image, formContainer, false);
        view.setTag(question);

        ((TextView) view.findViewById(R.id.tvNumber)).setText(number + ". ");
        ((TextView) view.findViewById(R.id.tvQuestionTitle)).setText(question.getTitle());

        FrameLayout uploadContainer = view.findViewById(R.id.layoutImageUpload);
        ImageView btnRemove = view.findViewById(R.id.btnRemoveImage);
        ImageView ivSelected = view.findViewById(R.id.ivSelectedImage);
        LinearLayout placeholder = view.findViewById(R.id.layoutPlaceholder);

        // Pre-fill Logic
        if (collectedAnswers.containsKey(question.getTitle())) {
            placeholder.setVisibility(View.GONE);
            ivSelected.setVisibility(View.VISIBLE);
            // System icon
            ivSelected.setImageResource(android.R.drawable.checkbox_on_background);
            btnRemove.setVisibility(View.VISIBLE);
        }

        uploadContainer.setOnClickListener(v -> {
            if (!collectedAnswers.containsKey(question.getTitle())) {
                activeImageContainerView = view;
                activeImageQuestionTitle = question.getTitle();
                imagePickerLauncher.launch("image/*");
            }
        });

        btnRemove.setOnClickListener(v -> {
            ivSelected.setVisibility(View.GONE);
            btnRemove.setVisibility(View.GONE);
            placeholder.setVisibility(View.VISIBLE);
            view.findViewById(R.id.progressBar).setVisibility(View.GONE);
            collectedAnswers.remove(question.getTitle());
        });

        formContainer.addView(view);
    }

    private void uploadImageToFirebase(Uri uri, View questionView, String questionTitle) {
        LinearLayout placeholder = questionView.findViewById(R.id.layoutPlaceholder);
        ProgressBar progressBar = questionView.findViewById(R.id.progressBar);
        ImageView ivSelected = questionView.findViewById(R.id.ivSelectedImage);
        ImageView btnRemove = questionView.findViewById(R.id.btnRemoveImage);

        placeholder.setVisibility(View.VISIBLE);
        progressBar.setVisibility(View.VISIBLE);

        String filename = "reports/" + UUID.randomUUID().toString() + ".jpg";
        StorageReference ref = storage.getReference().child(filename);

        ref.putFile(uri)
                .addOnSuccessListener(taskSnapshot -> {
                    ref.getDownloadUrl().addOnSuccessListener(downloadUrl -> {
                        progressBar.setVisibility(View.GONE);
                        placeholder.setVisibility(View.GONE);

                        ivSelected.setVisibility(View.VISIBLE);
                        // System icon
                        ivSelected.setImageResource(android.R.drawable.checkbox_on_background);
                        btnRemove.setVisibility(View.VISIBLE);

                        // Save directly to map
                        collectedAnswers.put(questionTitle, downloadUrl.toString());
                    });
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Upload Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}