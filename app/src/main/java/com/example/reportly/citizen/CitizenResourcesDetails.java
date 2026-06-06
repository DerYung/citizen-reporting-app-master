package com.example.reportly.citizen;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.bumptech.glide.Glide;
import com.example.reportly.R;
import com.example.reportly.models.Resource;

import java.util.Date;

/**
 * Activity to display full details of a resource for Citizens.
 * Shows title, description, thumbnail, attached files, and external links.
 */
public class CitizenResourcesDetails extends AppCompatActivity {

    private Resource resource;

    // Views
    private Toolbar toolbar;
    private ImageView actionShare;
    private TextView tvTitle, tvDate, tvCategory, tvDescription;
    private ImageView ivThumbnail;
    private LinearLayout fileSection, linksSection, linksContainer;
    private Button btnOpenFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_citizen_resources_details);

        initViews();
        loadResource();
        setupListeners();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolBar);
        actionShare = findViewById(R.id.action_share);
        tvTitle = findViewById(R.id.tv_title);
        tvDate = findViewById(R.id.tv_date);
        tvCategory = findViewById(R.id.tv_category);
        tvDescription = findViewById(R.id.tv_description);
        ivThumbnail = findViewById(R.id.iv_thumbnail);
        fileSection = findViewById(R.id.file_section);
        linksSection = findViewById(R.id.links_section);
        linksContainer = findViewById(R.id.links_container);
        btnOpenFile = findViewById(R.id.btn_open_file);
    }

    private void loadResource() {
        Intent intent = getIntent();
        if (intent.hasExtra("RESOURCE_DATA")) {
            resource = (Resource) intent.getSerializableExtra("RESOURCE_DATA");
        }

        if (resource == null) {
            finish();
            return;
        }

        // Populate views
        tvTitle.setText(resource.getTitle() != null ? resource.getTitle() : "Untitled");
        tvDescription.setText(resource.getDescription() != null ? resource.getDescription() : "");

        // Format date
        if (resource.getTimestamp() > 0) {
            String dateString = "Published: " + DateFormat.format("MMM dd, yyyy", new Date(resource.getTimestamp()));
            tvDate.setText(dateString);
        }

        // Category
        if (resource.getCategory() != null && !resource.getCategory().isEmpty()) {
            tvCategory.setText("Category: " + resource.getCategory());
            tvCategory.setVisibility(View.VISIBLE);
        } else {
            tvCategory.setVisibility(View.GONE);
        }

        // Thumbnail
        if (resource.getThumbnailUrl() != null && !resource.getThumbnailUrl().isEmpty()) {
            ivThumbnail.setVisibility(View.VISIBLE);
            Glide.with(this)
                    .load(resource.getThumbnailUrl())
                    .into(ivThumbnail);
        } else {
            ivThumbnail.setVisibility(View.GONE);
        }

        // File section
        if (resource.getFileUrl() != null && !resource.getFileUrl().isEmpty()) {
            fileSection.setVisibility(View.VISIBLE);
            
            // Update button text based on file type
            String fileType = resource.getFileType();
            if (fileType != null && !fileType.isEmpty() && !fileType.equals("None")) {
                btnOpenFile.setText("Open " + fileType + " File");
            }
        } else {
            fileSection.setVisibility(View.GONE);
        }

        // Links section
        if (resource.getExternalLinks() != null && !resource.getExternalLinks().isEmpty()) {
            linksSection.setVisibility(View.VISIBLE);
            populateLinks();
        } else {
            linksSection.setVisibility(View.GONE);
        }
    }

    private void populateLinks() {
        linksContainer.removeAllViews();

        for (String link : resource.getExternalLinks()) {
            TextView linkView = new TextView(this);
            linkView.setText(link);
            linkView.setTextColor(getResources().getColor(R.color.teal));
            linkView.setTextSize(14);
            linkView.setPadding(0, 8, 0, 8);
            linkView.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_link, 0, 0, 0);
            linkView.setCompoundDrawablePadding(16);
            
            linkView.setOnClickListener(v -> {
                Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(link));
                startActivity(browserIntent);
            });

            linksContainer.addView(linkView);
        }
    }

    private void setupListeners() {
        // Back navigation
        toolbar.setNavigationOnClickListener(v -> finish());

        // Share button
        actionShare.setOnClickListener(v -> shareResource());

        // Open file button
        btnOpenFile.setOnClickListener(v -> openFile());
    }

    private void shareResource() {
        if (resource == null) return;

        String shareText = resource.getTitle() + "\n\n" + resource.getDescription();
        
        if (resource.getFileUrl() != null && !resource.getFileUrl().isEmpty()) {
            shareText += "\n\nResource: " + resource.getFileUrl();
        }
        
        if (resource.getExternalLinks() != null && !resource.getExternalLinks().isEmpty()) {
            shareText += "\n\nLinks:";
            for (String link : resource.getExternalLinks()) {
                shareText += "\n• " + link;
            }
        }

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, resource.getTitle());
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        startActivity(Intent.createChooser(shareIntent, "Share via"));
    }

    private void openFile() {
        if (resource == null || resource.getFileUrl() == null) return;

        try {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(resource.getFileUrl()));
            startActivity(browserIntent);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}