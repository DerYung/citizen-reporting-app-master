package com.example.reportly.admin;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.reportly.R;
import com.example.reportly.models.Resource;
import com.example.reportly.repositories.ResourceRepository;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class AdminCreateResourceActivity extends AppCompatActivity {

    private static final String TAG = "AdminCreateResource";
    private static final int REQUEST_PICK_THUMBNAIL = 1001;
    private static final int REQUEST_PICK_FILE = 1002;

    private ImageView btnBack, ivThumbnailPreview;
    private TextInputEditText etTitle, etDescription, etThumbnail, etFile;
    private Spinner spinnerCategory;
    private TextView tvMainHeader;
    private ChipGroup chipGroupLinks;
    private Chip chipAddLink;
    private ProgressBar progressBar;
    private Button btnSave;

    private ResourceRepository repository;
    private Resource currentResource;
    private boolean isEditMode = false;
    private Uri selectedThumbnailUri, selectedFileUri;
    private String autoDetectedFileType = "";
    private List<String> externalLinks = new ArrayList<>();
    private String uploadedThumbnailUrl, uploadedFileUrl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_create_resource);

        repository = new ResourceRepository();
        initViews();
        setupSpinners();
        setupListeners();
        checkEditMode();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btn_back);
        tvMainHeader = findViewById(R.id.tv_add_material);
        etTitle = findViewById(R.id.et_title);
        etDescription = findViewById(R.id.et_description);
        etThumbnail = findViewById(R.id.et_thumbnail);
        etFile = findViewById(R.id.et_file);
        spinnerCategory = findViewById(R.id.spinner_category);
        chipGroupLinks = findViewById(R.id.chip_group_links);
        chipAddLink = findViewById(R.id.chip_add_link);
        ivThumbnailPreview = findViewById(R.id.iv_thumbnail_preview);
        progressBar = findViewById(R.id.progress_bar);
        btnSave = findViewById(R.id.btn_save);
    }

    private void setupSpinners() {
        // Now that you fixed the XML ID, this standard adapter will work perfectly
        String[] categories = getResources().getStringArray(R.array.resource_categories);
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, R.id.spinnerText, categories);
        catAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        spinnerCategory.setAdapter(catAdapter);
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());
        etThumbnail.setOnClickListener(v -> pickThumbnail());
        etFile.setOnClickListener(v -> pickFile());
        chipAddLink.setOnClickListener(v -> showAddLinkDialog());
        btnSave.setOnClickListener(v -> saveResource());
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            if (requestCode == REQUEST_PICK_THUMBNAIL) {
                selectedThumbnailUri = uri;
                etThumbnail.setText("Selected");
                ivThumbnailPreview.setVisibility(View.VISIBLE);
                Glide.with(this).load(uri).into(ivThumbnailPreview);
            } else if (requestCode == REQUEST_PICK_FILE) {
                selectedFileUri = uri;
                String name = getFileName(uri);
                etFile.setText(name);

                // Automatically extract extension for the Resource model
                if (name != null && name.contains(".")) {
                    autoDetectedFileType = name.substring(name.lastIndexOf("."));
                } else {
                    autoDetectedFileType = ".file";
                }
            }
        }
    }

    private String getFileName(Uri uri) {
        String result = null;
        if (uri.getScheme().equals("content")) {
            try (android.database.Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (index != -1) result = cursor.getString(index);
                }
            }
        }
        return (result == null) ? uri.getLastPathSegment() : result;
    }

    private void saveResource() {
        String title = etTitle.getText().toString().trim();
        String desc = etDescription.getText().toString().trim();
        if (title.isEmpty()) { etTitle.setError("Required"); return; }

        setLoading(true);
        uploadThumbnailChain(title, desc);
    }

    private void uploadThumbnailChain(String t, String d) {
        if (selectedThumbnailUri != null) {
            repository.uploadThumbnail(selectedThumbnailUri, new ResourceRepository.UploadCallback() {
                @Override public void onSuccess(String url) { uploadedThumbnailUrl = url; uploadFileChain(t, d); }
                @Override public void onError(Exception e) { setLoading(false); Toast.makeText(AdminCreateResourceActivity.this, "Thumbnail Fail: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
                @Override public void onProgress(int p) { progressBar.setProgress(p/2); }
            });
        } else { uploadFileChain(t, d); }
    }

    private void uploadFileChain(String t, String d) {
        if (selectedFileUri != null) {
            repository.uploadResourceFile(selectedFileUri, autoDetectedFileType, new ResourceRepository.UploadCallback() {
                @Override public void onSuccess(String url) { uploadedFileUrl = url; finalSave(t, d); }
                @Override public void onError(Exception e) { setLoading(false); Toast.makeText(AdminCreateResourceActivity.this, "File Fail: " + e.getMessage(), Toast.LENGTH_SHORT).show(); }
                @Override public void onProgress(int p) { progressBar.setProgress(50 + p/2); }
            });
        } else { finalSave(t, d); }
    }

    private void finalSave(String t, String d) {
        Resource r = isEditMode ? currentResource : new Resource();
        r.setTitle(t); r.setDescription(d);
        r.setCategory(spinnerCategory.getSelectedItem().toString());
        r.setFileType(autoDetectedFileType);
        r.setThumbnailUrl(uploadedThumbnailUrl); r.setFileUrl(uploadedFileUrl);
        r.setExternalLinks(new ArrayList<>(externalLinks));

        ResourceRepository.OperationCallback cb = new ResourceRepository.OperationCallback() {
            @Override public void onSuccess() {
                setLoading(false);
                Toast.makeText(AdminCreateResourceActivity.this, "Resource Saved!", Toast.LENGTH_SHORT).show();
                setResult(Activity.RESULT_OK);
                finish();
            }
            @Override public void onError(Exception e) {
                setLoading(false);
                Toast.makeText(AdminCreateResourceActivity.this, "Firestore Fail: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };

        if (isEditMode) repository.updateResource(r, cb); else repository.createResource(r, cb);
    }

    private void showAddLinkDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add Link");
        final EditText input = new EditText(this);
        input.setHint("https://...");
        builder.setView(input);
        builder.setPositiveButton("Add", (dialog, which) -> {
            String link = input.getText().toString().trim();
            if (!link.isEmpty()) {
                if (!link.startsWith("http")) link = "https://" + link;
                externalLinks.add(link);
                refreshLinkChips();
            }
        });
        builder.show();
    }

    private void refreshLinkChips() {
        chipGroupLinks.removeAllViews();
        for (int i = 0; i < externalLinks.size(); i++) {
            final int index = i;
            Chip chip = new Chip(this);
            chip.setText("Link " + (i + 1));
            chip.setCloseIconVisible(true);
            chip.setOnCloseIconClickListener(v -> {
                externalLinks.remove(index);
                refreshLinkChips();
            });
            chipGroupLinks.addView(chip);
        }
        chipGroupLinks.addView(chipAddLink);
    }

    private void checkEditMode() {
        Intent intent = getIntent();
        if (intent.getBooleanExtra("EDIT_MODE", false)) {
            isEditMode = true;
            currentResource = (Resource) intent.getSerializableExtra("RESOURCE_DATA");
            if (currentResource != null) {
                tvMainHeader.setText("Edit Material");
                etTitle.setText(currentResource.getTitle());
                etDescription.setText(currentResource.getDescription());
                uploadedThumbnailUrl = currentResource.getThumbnailUrl();
                uploadedFileUrl = currentResource.getFileUrl();
                autoDetectedFileType = currentResource.getFileType();
                if (uploadedThumbnailUrl != null) {
                    ivThumbnailPreview.setVisibility(View.VISIBLE);
                    Glide.with(this).load(uploadedThumbnailUrl).into(ivThumbnailPreview);
                }
                if (uploadedFileUrl != null) etFile.setText("File Attached");
                if (currentResource.getExternalLinks() != null) {
                    externalLinks = new ArrayList<>(currentResource.getExternalLinks());
                    refreshLinkChips();
                }
            }
        }
    }

    private void setLoading(boolean l) {
        progressBar.setVisibility(l ? View.VISIBLE : View.GONE);
        btnSave.setEnabled(!l);
    }

    private void pickThumbnail() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        startActivityForResult(i, REQUEST_PICK_THUMBNAIL);
    }

    private void pickFile() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("*/*");
        startActivityForResult(i, REQUEST_PICK_FILE);
    }
}