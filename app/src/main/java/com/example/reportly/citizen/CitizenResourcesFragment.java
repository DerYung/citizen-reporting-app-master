package com.example.reportly.citizen;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.adapters.CitizenResourcesAdapter;
import com.example.reportly.models.Resource;
import com.example.reportly.repositories.ResourceRepository;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

/**
 * Fragment for displaying resources to Citizens.
 * This is a read-only view with search and share functionality.
 */
public class CitizenResourcesFragment extends Fragment {

    private static final String TAG = "CitizenResourcesFragment";

    private RecyclerView recyclerView;
    private CitizenResourcesAdapter adapter;
    private List<Resource> resourceList;
    private ResourceRepository repository;
    private ListenerRegistration listenerRegistration;

    private ImageView actionSearch;
    private TextInputLayout searchLayout;
    private EditText searchInput;
    private LinearLayout emptyState;
    private ProgressBar progressBar;

    private boolean isSearchVisible = false;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = new ResourceRepository();
        resourceList = new ArrayList<>();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_citizen_resources, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Initialize views
        recyclerView = view.findViewById(R.id.resources_recycler_view);
        actionSearch = view.findViewById(R.id.action_search);
        searchLayout = view.findViewById(R.id.search_layout);
        searchInput = view.findViewById(R.id.search_input);
        emptyState = view.findViewById(R.id.empty_state);
        progressBar = view.findViewById(R.id.progress_bar);

        // Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new CitizenResourcesAdapter(resourceList);
        recyclerView.setAdapter(adapter);

        // Setup share listener
        adapter.setOnShareClickListener(this::shareResource);

        // Setup search toggle
        actionSearch.setOnClickListener(v -> toggleSearch());

        // Setup search text watcher
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
                updateEmptyState();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Load resources
        loadResources();
    }

    private void toggleSearch() {
        isSearchVisible = !isSearchVisible;
        searchLayout.setVisibility(isSearchVisible ? View.VISIBLE : View.GONE);
        
        if (!isSearchVisible) {
            searchInput.setText("");
            adapter.filter("");
        }
    }

    private void loadResources() {
        progressBar.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
        emptyState.setVisibility(View.GONE);

        // Add real-time listener
        listenerRegistration = repository.addResourcesListener((querySnapshot, error) -> {
            progressBar.setVisibility(View.GONE);

            if (error != null) {
                Log.e(TAG, "Error loading resources", error);
                Toast.makeText(getContext(), "Error loading resources", Toast.LENGTH_SHORT).show();
                updateEmptyState();
                return;
            }

            if (querySnapshot != null) {
                resourceList.clear();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    Resource resource = doc.toObject(Resource.class);
                    if (resource != null) {
                        resource.setResourceId(doc.getId());
                        resourceList.add(resource);
                    }
                }
                adapter.updateList(resourceList);
                updateEmptyState();
            }
        });
    }

    private void updateEmptyState() {
        if (adapter.getItemCount() == 0) {
            recyclerView.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyState.setVisibility(View.GONE);
        }
    }

    private void shareResource(Resource resource) {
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Remove listener to prevent memory leaks
        if (listenerRegistration != null) {
            listenerRegistration.remove();
        }
    }
}