package com.example.reportly.repositories;

import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.reportly.models.Resource;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Repository class for Resource CRUD operations with Firestore.
 * Handles both database operations and file uploads to Firebase Storage.
 */
public class ResourceRepository {
    private static final String TAG = "ResourceRepository";
    private static final String COLLECTION_NAME = "resources";
    private static final String STORAGE_THUMBNAILS = "resource_thumbnails";
    private static final String STORAGE_FILES = "resource_files";

    private final FirebaseFirestore db;
    private final FirebaseStorage storage;
    private final CollectionReference resourcesCollection;

    public ResourceRepository() {
        db = FirebaseFirestore.getInstance();
        storage = FirebaseStorage.getInstance();
        resourcesCollection = db.collection(COLLECTION_NAME);
    }

    /**
     * Interface for resource list callbacks
     */
    public interface ResourceListCallback {
        void onSuccess(List<Resource> resources);
        void onError(Exception e);
    }

    /**
     * Interface for single resource callbacks
     */
    public interface ResourceCallback {
        void onSuccess(Resource resource);
        void onError(Exception e);
    }

    /**
     * Interface for operation callbacks (create, update, delete)
     */
    public interface OperationCallback {
        void onSuccess();
        void onError(Exception e);
    }

    /**
     * Interface for file upload callbacks with progress
     */
    public interface UploadCallback {
        void onProgress(int progress);
        void onSuccess(String downloadUrl);
        void onError(Exception e);
    }

    /**
     * Add a real-time listener for all resources, ordered by timestamp descending.
     * Returns the registration so it can be removed when no longer needed.
     */
    public ListenerRegistration addResourcesListener(EventListener<QuerySnapshot> listener) {
        return resourcesCollection
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener(listener);
    }

    /**
     * Add a real-time listener for resources filtered by category.
     */
    public ListenerRegistration addResourcesByCategoryListener(String category, EventListener<QuerySnapshot> listener) {
        return resourcesCollection
                .whereEqualTo("category", category)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener(listener);
    }

    /**
     * Get all resources (one-time fetch)
     */
    public void getAllResources(ResourceListCallback callback) {
        resourcesCollection
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    List<Resource> resources = new ArrayList<>();
                    querySnapshot.forEach(doc -> {
                        Resource resource = doc.toObject(Resource.class);
                        resource.setResourceId(doc.getId());
                        resources.add(resource);
                    });
                    callback.onSuccess(resources);
                })
                .addOnFailureListener(callback::onError);
    }

    /**
     * Get a single resource by ID
     */
    public void getResourceById(String resourceId, ResourceCallback callback) {
        resourcesCollection.document(resourceId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Resource resource = doc.toObject(Resource.class);
                        if (resource != null) {
                            resource.setResourceId(doc.getId());
                        }
                        callback.onSuccess(resource);
                    } else {
                        callback.onError(new Exception("Resource not found"));
                    }
                })
                .addOnFailureListener(callback::onError);
    }

    /**
     * Create a new resource
     */
    public void createResource(Resource resource, OperationCallback callback) {
        resource.setTimestamp(System.currentTimeMillis());
        
        resourcesCollection.add(resource)
                .addOnSuccessListener(documentReference -> {
                    Log.d(TAG, "Resource created with ID: " + documentReference.getId());
                    callback.onSuccess();
                })
                .addOnFailureListener(callback::onError);
    }

    /**
     * Update an existing resource
     */
    public void updateResource(Resource resource, OperationCallback callback) {
        if (resource.getResourceId() == null || resource.getResourceId().isEmpty()) {
            callback.onError(new Exception("Resource ID is required for update"));
            return;
        }

        resourcesCollection.document(resource.getResourceId())
                .set(resource)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Resource updated: " + resource.getResourceId());
                    callback.onSuccess();
                })
                .addOnFailureListener(callback::onError);
    }

    /**
     * Delete a resource
     */
    public void deleteResource(String resourceId, OperationCallback callback) {
        // First get the resource to delete associated files
        getResourceById(resourceId, new ResourceCallback() {
            @Override
            public void onSuccess(Resource resource) {
                // Delete the document
                resourcesCollection.document(resourceId)
                        .delete()
                        .addOnSuccessListener(aVoid -> {
                            Log.d(TAG, "Resource deleted: " + resourceId);
                            
                            // Also delete associated files from storage
                            if (resource != null) {
                                deleteFileFromStorage(resource.getThumbnailUrl());
                                deleteFileFromStorage(resource.getFileUrl());
                            }
                            
                            callback.onSuccess();
                        })
                        .addOnFailureListener(callback::onError);
            }

            @Override
            public void onError(Exception e) {
                // Try to delete anyway
                resourcesCollection.document(resourceId)
                        .delete()
                        .addOnSuccessListener(aVoid -> callback.onSuccess())
                        .addOnFailureListener(callback::onError);
            }
        });
    }

    /**
     * Upload a thumbnail image to Firebase Storage
     */
    public void uploadThumbnail(Uri imageUri, UploadCallback callback) {
        String fileName = UUID.randomUUID().toString() + ".jpg";
        StorageReference thumbnailRef = storage.getReference()
                .child(STORAGE_THUMBNAILS)
                .child(fileName);

        uploadFile(thumbnailRef, imageUri, callback);
    }

    /**
     * Upload a resource file to Firebase Storage
     */
    public void uploadResourceFile(Uri fileUri, String fileType, UploadCallback callback) {
        String extension = fileType.startsWith(".") ? fileType : "." + fileType;
        String fileName = UUID.randomUUID().toString() + extension;
        StorageReference fileRef = storage.getReference()
                .child(STORAGE_FILES)
                .child(fileName);

        uploadFile(fileRef, fileUri, callback);
    }

    /**
     * Generic file upload method
     */
    private void uploadFile(StorageReference storageRef, Uri fileUri, UploadCallback callback) {
        UploadTask uploadTask = storageRef.putFile(fileUri);

        uploadTask.addOnProgressListener(snapshot -> {
            double progress = (100.0 * snapshot.getBytesTransferred()) / snapshot.getTotalByteCount();
            callback.onProgress((int) progress);
        }).addOnSuccessListener(taskSnapshot -> {
            storageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                callback.onSuccess(uri.toString());
            }).addOnFailureListener(callback::onError);
        }).addOnFailureListener(callback::onError);
    }

    /**
     * Delete a file from Firebase Storage given its download URL
     */
    private void deleteFileFromStorage(String downloadUrl) {
        if (downloadUrl == null || downloadUrl.isEmpty()) {
            return;
        }
        
        try {
            StorageReference fileRef = storage.getReferenceFromUrl(downloadUrl);
            fileRef.delete()
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "File deleted: " + downloadUrl))
                    .addOnFailureListener(e -> Log.w(TAG, "Failed to delete file: " + downloadUrl, e));
        } catch (Exception e) {
            Log.w(TAG, "Invalid storage URL: " + downloadUrl, e);
        }
    }

    /**
     * Search resources by title (client-side filtering for simplicity)
     * For production, consider using Algolia or similar for full-text search
     */
    public void searchResources(String query, ResourceListCallback callback) {
        getAllResources(new ResourceListCallback() {
            @Override
            public void onSuccess(List<Resource> resources) {
                List<Resource> filtered = new ArrayList<>();
                String lowerQuery = query.toLowerCase();
                
                for (Resource resource : resources) {
                    if ((resource.getTitle() != null && resource.getTitle().toLowerCase().contains(lowerQuery)) ||
                        (resource.getDescription() != null && resource.getDescription().toLowerCase().contains(lowerQuery))) {
                        filtered.add(resource);
                    }
                }
                
                callback.onSuccess(filtered);
            }

            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }
}
