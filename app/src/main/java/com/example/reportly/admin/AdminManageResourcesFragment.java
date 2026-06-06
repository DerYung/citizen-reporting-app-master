package com.example.reportly.admin;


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
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.reportly.R;
import com.example.reportly.adapters.AdminResourcesAdapter;
import com.example.reportly.models.Resource;
import com.example.reportly.repositories.ResourceRepository;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

/**
 * Fragment for Admin users to manage resources.
 * Includes full CRUD operations: Create, Read, Update, Delete.
 */
public class AdminManageResourcesFragment extends Fragment {

    private static final String TAG = "AdminManageResources";
    private static final int REQUEST_CREATE_RESOURCE = 1001;
    private static final int REQUEST_EDIT_RESOURCE = 1002;

    private RecyclerView recyclerView;
    private AdminResourcesAdapter adapter;
    private List<Resource> resourceList;
    private ResourceRepository repository;
    private ListenerRegistration listenerRegistration;

    private ImageView actionSearch;
    private TextInputLayout searchLayout;
    private EditText searchInput;
    private LinearLayout emptyState;
    private ProgressBar progressBar;
    private android.widget.Button btnCreateResource;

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
        return inflater.inflate(R.layout.fragment_admin_manage_resources, container, false);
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
        btnCreateResource = view.findViewById(R.id.btn_create_resource);

        // Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new AdminResourcesAdapter(resourceList);
        recyclerView.setAdapter(adapter);

        // Setup adapter action listener
        adapter.setOnResourceActionListener(new AdminResourcesAdapter.OnResourceActionListener() {
            @Override
            public void onEditClick(Resource resource) {
                editResource(resource);
            }

            @Override
            public void onDeleteClick(Resource resource) {
                confirmDeleteResource(resource);
            }

            @Override
            public void onItemClick(Resource resource) {
                // Open for viewing/editing
                editResource(resource);
            }
        });

        // Setup Create Resource button
        btnCreateResource.setOnClickListener(v -> openCreateResourceActivity());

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

    private void openCreateResourceActivity() {
        Intent intent = new Intent(getActivity(), AdminCreateResourceActivity.class);
        startActivityForResult(intent, REQUEST_CREATE_RESOURCE);
    }

    private void editResource(Resource resource) {
        Intent intent = new Intent(getActivity(), AdminCreateResourceActivity.class);
        intent.putExtra("RESOURCE_DATA", resource);
        intent.putExtra("EDIT_MODE", true);
        startActivityForResult(intent, REQUEST_EDIT_RESOURCE);
    }

    private void confirmDeleteResource(Resource resource) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Resource")
                .setMessage("Are you sure you want to delete \"" + resource.getTitle() + "\"?")
                .setPositiveButton("Delete", (dialog, which) -> deleteResource(resource))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteResource(Resource resource) {
        repository.deleteResource(resource.getResourceId(), new ResourceRepository.OperationCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(getContext(), "Resource deleted", Toast.LENGTH_SHORT).show();
                // The real-time listener will automatically update the list
            }

            @Override
            public void onError(Exception e) {
                Log.e(TAG, "Error deleting resource", e);
                Toast.makeText(getContext(), "Error deleting resource", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        // The real-time listener will automatically update the list when resources change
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
