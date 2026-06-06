package com.example.reportly.admin;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.appcompat.widget.Toolbar;

import com.example.reportly.R;
import com.example.reportly.models.FormTemplate;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class AdminFormBuilderActivity extends AppCompatActivity {

    // UI Components
    private LinearLayout formContainer;
    private EditText etFormTitle;
    private Button btnAddSection, btnSaveForm;
    private ImageView btnPrevPage, btnNextPage;
    private TextView tvPageIndicator;

    // Data Management
    private List<View> sectionViews = new ArrayList<>();
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private int currentSectionIndex = 0;

    // Edit Mode Tracking
    private String editingFormId = null;
    private boolean isEditMode = false;

    // Organization Data
    private String currentOrgName = "ReportLy Official"; // Default
    private String currentOrgId = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_form_builder);

        // 1. Initialize Firebase
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        // 2. Get Current Org ID (UID)
        if (mAuth.getCurrentUser() != null) {
            currentOrgId = mAuth.getCurrentUser().getUid();
        }

        // 3. Bind Views
        formContainer = findViewById(R.id.formContainer);
        etFormTitle = findViewById(R.id.etFormTitle);
        btnAddSection = findViewById(R.id.btnAddSection);
        btnSaveForm = findViewById(R.id.btnSaveForm);

        btnPrevPage = findViewById(R.id.btnPrevPage);
        btnNextPage = findViewById(R.id.btnNextPage);
        tvPageIndicator = findViewById(R.id.tvPageIndicator);

        Toolbar toolbar = findViewById(R.id.toolBar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        // 4. Setup Listeners
        btnAddSection.setOnClickListener(v -> addNewSection());
        btnSaveForm.setOnClickListener(v -> saveFormStructure());

        btnPrevPage.setOnClickListener(v -> {
            if (currentSectionIndex > 0) {
                currentSectionIndex--;
                updatePaginationUI();
            }
        });

        btnNextPage.setOnClickListener(v -> {
            if (currentSectionIndex < sectionViews.size() - 1) {
                currentSectionIndex++;
                updatePaginationUI();
            }
        });

        // 5. Load Data logic
        if (getIntent().hasExtra("FORM_DATA") && getIntent().hasExtra("FORM_ID")) {
            isEditMode = true;
            editingFormId = getIntent().getStringExtra("FORM_ID");
            FormTemplate formToEdit = (FormTemplate) getIntent().getSerializableExtra("FORM_DATA");

            if (formToEdit != null) {
                // Restore existing details
                if (formToEdit.getOrganizationName() != null)
                    currentOrgName = formToEdit.getOrganizationName();
                if (formToEdit.getOrganizationId() != null)
                    currentOrgId = formToEdit.getOrganizationId();

                loadFormData(formToEdit);
            }
        } else {
            addNewSection(); // Start with Page 1
            // Fetch name immediately for new forms
            fetchAdminOrganizationName();
        }
    }

    private void fetchAdminOrganizationName() {
        if (currentOrgId == null)
            return;

        db.collection("admins").document(currentOrgId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String name = documentSnapshot.getString("displayName");
                        if (name != null && !name.isEmpty()) {
                            currentOrgName = name;
                            Log.d("AdminBuilder", "Organization fetched: " + currentOrgName);
                        }
                    }
                })
                .addOnFailureListener(e -> Log.e("AdminBuilder", "Error fetching org name", e));
    }

    // =====================================================
    // PAGINATION LOGIC
    // =====================================================
    private void updatePaginationUI() {
        int totalPages = sectionViews.size();
        if (totalPages == 0) {
            tvPageIndicator.setText("Page 0 of 0");
            return;
        }

        if (currentSectionIndex >= totalPages)
            currentSectionIndex = totalPages - 1;
        if (currentSectionIndex < 0)
            currentSectionIndex = 0;

        tvPageIndicator.setText("Page " + (currentSectionIndex + 1) + " of " + totalPages);

        btnPrevPage.setAlpha(currentSectionIndex == 0 ? 0.3f : 1.0f);
        btnPrevPage.setEnabled(currentSectionIndex != 0);

        btnNextPage.setAlpha(currentSectionIndex == totalPages - 1 ? 0.3f : 1.0f);
        btnNextPage.setEnabled(currentSectionIndex != totalPages - 1);

        for (int i = 0; i < sectionViews.size(); i++) {
            sectionViews.get(i).setVisibility(i == currentSectionIndex ? View.VISIBLE : View.GONE);
        }
    }

    // =====================================================
    // SECTION & QUESTION LOGIC
    // =====================================================
    private void addNewSection() {
        try {
            View sectionView = LayoutInflater.from(this).inflate(R.layout.item_admin_builder_section, formContainer,
                    false);
            EditText etSectionTitle = sectionView.findViewById(R.id.etSectionTitle);
            etSectionTitle.setText("Page " + (sectionViews.size() + 1) + " Title");

            LinearLayout questionsContainer = sectionView.findViewById(R.id.sectionQuestionsContainer);
            Button btnAddQuestion = sectionView.findViewById(R.id.btnAddQuestion);
            View btnDeleteSection = sectionView.findViewById(R.id.btnDeleteSection);

            btnAddQuestion.setOnClickListener(v -> showQuestionTypePopup(v, questionsContainer));

            btnDeleteSection.setOnClickListener(v -> {
                if (sectionViews.size() <= 1) {
                    Toast.makeText(this, "Cannot delete the only page.", Toast.LENGTH_SHORT).show();
                    return;
                }
                int indexToRemove = sectionViews.indexOf(sectionView);
                formContainer.removeView(sectionView);
                sectionViews.remove(sectionView);
                if (currentSectionIndex >= indexToRemove && currentSectionIndex > 0)
                    currentSectionIndex--;
                updatePaginationUI();
            });

            formContainer.addView(sectionView);
            sectionViews.add(sectionView);
            currentSectionIndex = sectionViews.size() - 1;
            updatePaginationUI();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showQuestionTypePopup(View anchorView, LinearLayout parentContainer) {
        PopupMenu popup = new PopupMenu(AdminFormBuilderActivity.this, anchorView);
        popup.getMenu().add(0, 0, 0, "Short Text");
        popup.getMenu().add(0, 1, 0, "Date & Time");
        popup.getMenu().add(0, 2, 0, "Location");
        popup.getMenu().add(0, 3, 0, "Multiple Choice (MCQ)");
        popup.getMenu().add(0, 4, 0, "Image Upload"); // Added Image Option

        popup.setOnMenuItemClickListener(item -> {
            String type = "TEXT";
            if (item.getItemId() == 1)
                type = "DATE";
            if (item.getItemId() == 2)
                type = "LOCATION";
            if (item.getItemId() == 3)
                type = "MCQ";
            if (item.getItemId() == 4)
                type = "IMAGE"; // Handle Image selection

            addQuestionToSection(parentContainer, type);
            return true;
        });
        popup.show();
    }

    private void addQuestionToSection(LinearLayout questionsContainer, String type) {
        try {
            View questionView;
            if (type.equals("DATE"))
                questionView = LayoutInflater.from(this).inflate(R.layout.item_admin_question_date, questionsContainer,
                        false);
            else if (type.equals("LOCATION"))
                questionView = LayoutInflater.from(this).inflate(R.layout.item_admin_question_location,
                        questionsContainer, false);
            else if (type.equals("MCQ"))
                questionView = LayoutInflater.from(this).inflate(R.layout.item_admin_question_mcq, questionsContainer,
                        false);
            else if (type.equals("IMAGE"))
                questionView = LayoutInflater.from(this).inflate(R.layout.item_admin_question_image, questionsContainer,
                        false); // Inflate Image Layout
            else
                questionView = LayoutInflater.from(this).inflate(R.layout.item_admin_question_text, questionsContainer,
                        false);

            questionView.setTag(type);
            TextView tvNumber = questionView.findViewById(R.id.tvNumber);
            EditText etTitle = questionView.findViewById(R.id.etQuestionTitle);
            View btnDelete = questionView.findViewById(R.id.btnDeleteQuestion);

            tvNumber.setText((questionsContainer.getChildCount() + 1) + ". ");
            btnDelete.setOnClickListener(v -> {
                questionsContainer.removeView(questionView);
                renumberQuestions(questionsContainer);
            });

            // Set Default Titles based on type
            if (type.equals("MCQ")) {
                etTitle.setText("Does the incident involve injury?");
                setupMCQLogic(questionView);
            } else if (type.equals("DATE")) {
                etTitle.setText("Date & Time");
            } else if (type.equals("LOCATION")) {
                etTitle.setText("Location");
            } else if (type.equals("IMAGE")) {
                etTitle.setText("Upload Photo"); // Default title for image
            } else {
                etTitle.setText("Description");
            }

            questionsContainer.addView(questionView);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setupMCQLogic(View questionView) {
        LinearLayout mcqOptionsContainer = questionView.findViewById(R.id.mcqOptionsContainer);
        View btnAddOption = questionView.findViewById(R.id.btnAddOption);

        View.OnClickListener addRowListener = v -> {
            View optionView = LayoutInflater.from(this).inflate(R.layout.item_admin_mcq_option, mcqOptionsContainer,
                    false);
            View btnRemove = optionView.findViewById(R.id.btnRemoveOption);
            btnRemove.setOnClickListener(removeBtn -> mcqOptionsContainer.removeView(optionView));
            mcqOptionsContainer.addView(optionView);
        };

        addRowListener.onClick(null);
        addRowListener.onClick(null);
        if (mcqOptionsContainer.getChildCount() >= 2) {
            ((EditText) mcqOptionsContainer.getChildAt(0).findViewById(R.id.etOptionValue)).setText("Yes");
            ((EditText) mcqOptionsContainer.getChildAt(1).findViewById(R.id.etOptionValue)).setText("No");
        }
        btnAddOption.setOnClickListener(addRowListener);
    }

    private void renumberQuestions(LinearLayout container) {
        for (int i = 0; i < container.getChildCount(); i++) {
            View child = container.getChildAt(i);
            TextView tvNum = child.findViewById(R.id.tvNumber);
            if (tvNum != null)
                tvNum.setText((i + 1) + ". ");
        }
    }

    private void loadFormData(FormTemplate form) {
        etFormTitle.setText(form.getFormTitle());
        if (form.getSections() != null) {
            for (FormTemplate.Section sectionData : form.getSections()) {
                View sectionView = LayoutInflater.from(this).inflate(R.layout.item_admin_builder_section, formContainer,
                        false);
                EditText etSectionTitle = sectionView.findViewById(R.id.etSectionTitle);
                etSectionTitle.setText(sectionData.getTitle());

                LinearLayout questionsContainer = sectionView.findViewById(R.id.sectionQuestionsContainer);
                Button btnAddQuestion = sectionView.findViewById(R.id.btnAddQuestion);
                View btnDeleteSection = sectionView.findViewById(R.id.btnDeleteSection);

                btnAddQuestion.setOnClickListener(v -> showQuestionTypePopup(v, questionsContainer));
                btnDeleteSection.setOnClickListener(v -> {
                    if (sectionViews.size() <= 1) {
                        Toast.makeText(this, "Cannot delete only page", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    int idx = sectionViews.indexOf(sectionView);
                    formContainer.removeView(sectionView);
                    sectionViews.remove(sectionView);
                    if (currentSectionIndex >= idx && currentSectionIndex > 0)
                        currentSectionIndex--;
                    updatePaginationUI();
                });

                if (sectionData.getQuestions() != null) {
                    for (FormTemplate.Question qData : sectionData.getQuestions()) {
                        restoreQuestion(questionsContainer, qData);
                    }
                }
                formContainer.addView(sectionView);
                sectionViews.add(sectionView);
            }
            currentSectionIndex = 0;
            updatePaginationUI();
        }
    }

    private void restoreQuestion(LinearLayout container, FormTemplate.Question qData) {
        String type = qData.getType();
        View questionView;

        // Restore correct layout based on type
        if ("DATE".equals(type))
            questionView = LayoutInflater.from(this).inflate(R.layout.item_admin_question_date, container, false);
        else if ("LOCATION".equals(type))
            questionView = LayoutInflater.from(this).inflate(R.layout.item_admin_question_location, container, false);
        else if ("MCQ".equals(type))
            questionView = LayoutInflater.from(this).inflate(R.layout.item_admin_question_mcq, container, false);
        else if ("IMAGE".equals(type))
            questionView = LayoutInflater.from(this).inflate(R.layout.item_admin_question_image, container, false); // Restore
                                                                                                                    // Image
                                                                                                                    // layout
        else
            questionView = LayoutInflater.from(this).inflate(R.layout.item_admin_question_text, container, false);

        questionView.setTag(type);
        EditText etTitle = questionView.findViewById(R.id.etQuestionTitle);
        etTitle.setText(qData.getTitle());
        TextView tvNumber = questionView.findViewById(R.id.tvNumber);
        tvNumber.setText((container.getChildCount() + 1) + ". ");

        questionView.findViewById(R.id.btnDeleteQuestion).setOnClickListener(v -> {
            container.removeView(questionView);
            renumberQuestions(container);
        });

        if ("MCQ".equals(type))
            restoreMCQOptions(questionView, qData.getOptions());

        // Restore sensitive checkbox state for ALL question types
        android.widget.CheckBox cbSensitive = questionView.findViewById(R.id.cbSensitive);
        if (cbSensitive != null) {
            cbSensitive.setChecked(qData.isSensitive());
        }

        container.addView(questionView);
    }

    private void restoreMCQOptions(View questionView, List<String> savedOptions) {
        LinearLayout mcqOptionsContainer = questionView.findViewById(R.id.mcqOptionsContainer);
        View btnAddOption = questionView.findViewById(R.id.btnAddOption);
        mcqOptionsContainer.removeAllViews();

        if (savedOptions != null) {
            for (String optionText : savedOptions) {
                View optionView = LayoutInflater.from(this).inflate(R.layout.item_admin_mcq_option, mcqOptionsContainer,
                        false);
                ((EditText) optionView.findViewById(R.id.etOptionValue)).setText(optionText);
                optionView.findViewById(R.id.btnRemoveOption)
                        .setOnClickListener(v -> mcqOptionsContainer.removeView(optionView));
                mcqOptionsContainer.addView(optionView);
            }
        }
        btnAddOption.setOnClickListener(v -> {
            View optionView = LayoutInflater.from(this).inflate(R.layout.item_admin_mcq_option, mcqOptionsContainer,
                    false);
            optionView.findViewById(R.id.btnRemoveOption)
                    .setOnClickListener(rem -> mcqOptionsContainer.removeView(optionView));
            mcqOptionsContainer.addView(optionView);
        });
    }

    // =====================================================
    // SAVE LOGIC
    // =====================================================
    private void saveFormStructure() {
        Log.d("AdminDebug", "Save Button Clicked");

        String mainTitle = etFormTitle.getText().toString().trim();
        if (mainTitle.isEmpty()) {
            etFormTitle.setError("Title is required");
            etFormTitle.requestFocus();
            return;
        }

        List<FormTemplate.Section> sectionsData = new ArrayList<>();

        try {
            for (int i = 0; i < formContainer.getChildCount(); i++) {
                View sectionView = formContainer.getChildAt(i);
                String secTitle = ((EditText) sectionView.findViewById(R.id.etSectionTitle)).getText().toString()
                        .trim();
                LinearLayout qContainer = sectionView.findViewById(R.id.sectionQuestionsContainer);
                List<FormTemplate.Question> questionsData = new ArrayList<>();

                for (int j = 0; j < qContainer.getChildCount(); j++) {
                    View qView = qContainer.getChildAt(j);
                    Object tag = qView.getTag();
                    String type = (tag != null) ? tag.toString() : "TEXT";
                    String qTitle = ((EditText) qView.findViewById(R.id.etQuestionTitle)).getText().toString().trim();

                    List<String> options = null;
                    if ("MCQ".equals(type)) {
                        options = new ArrayList<>();
                        LinearLayout optsContainer = qView.findViewById(R.id.mcqOptionsContainer);
                        if (optsContainer != null) {
                            for (int k = 0; k < optsContainer.getChildCount(); k++) {
                                View optRow = optsContainer.getChildAt(k);
                                EditText etOpt = optRow.findViewById(R.id.etOptionValue);
                                if (etOpt != null)
                                    options.add(etOpt.getText().toString().trim());
                            }
                        }
                    }
                    // Check if sensitive checkbox exists and is checked (for ALL question types)
                    boolean isSensitive = false;
                    android.widget.CheckBox cbSensitive = qView.findViewById(R.id.cbSensitive);
                    if (cbSensitive != null) {
                        isSensitive = cbSensitive.isChecked();
                    }

                    FormTemplate.Question question = new FormTemplate.Question(type, qTitle, options);
                    question.setSensitive(isSensitive);
                    questionsData.add(question);
                }
                sectionsData.add(new FormTemplate.Section(secTitle, questionsData));
            }
        } catch (Exception e) {
            Log.e("AdminDebug", "Scraping error", e);
            Toast.makeText(this, "Error processing form data", Toast.LENGTH_SHORT).show();
            return;
        }

        if (currentOrgId == null && mAuth.getCurrentUser() != null) {
            currentOrgId = mAuth.getCurrentUser().getUid();
        }

        FormTemplate finalForm = new FormTemplate(mainTitle, sectionsData, currentOrgName, currentOrgId);

        btnSaveForm.setEnabled(false);
        btnSaveForm.setText("Saving...");

        if (isEditMode && editingFormId != null) {
            db.collection("report_forms").document(editingFormId)
                    .set(finalForm)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Form Updated!", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        Log.e("AdminDebug", "Update error", e);
                        btnSaveForm.setEnabled(true);
                        btnSaveForm.setText("SAVE FORM");
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        } else {
            db.collection("report_forms")
                    .add(finalForm)
                    .addOnSuccessListener(documentReference -> {
                        Toast.makeText(this, "Form Created!", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e -> {
                        Log.e("AdminDebug", "Create error", e);
                        btnSaveForm.setEnabled(true);
                        btnSaveForm.setText("SAVE FORM");
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        }
    }
}